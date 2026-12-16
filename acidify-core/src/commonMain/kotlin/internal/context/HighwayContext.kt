package org.ntqqrev.acidify.internal.context

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import org.ntqqrev.acidify.AcidifyClient
import org.ntqqrev.acidify.internal.proto.message.media.*
import org.ntqqrev.acidify.internal.proto.misc.FavEmojiBdhExtInfo
import org.ntqqrev.acidify.internal.service.system.FetchHighwayInfo
import org.ntqqrev.acidify.internal.util.md5
import org.ntqqrev.acidify.internal.util.pbDecode
import org.ntqqrev.acidify.internal.util.pbEncode
import org.ntqqrev.acidify.internal.util.readUInt32BE
import org.ntqqrev.acidify.internal.util.toIpString
import org.ntqqrev.acidify.logging.Logger
import org.ntqqrev.acidify.model.message.MessageScene
import org.ntqqrev.acidify.spi.AsyncMediaReader
import org.ntqqrev.acidify.spi.MediaSource
import org.ntqqrev.acidify.spi.readFully
import org.ntqqrev.acidify.spi.use
import kotlin.time.Duration.Companion.milliseconds

/**
 * NTQQ Highway (BDH) uploader (`common/bdh_multi_upload`).
 *
 * Implements the official 3-phase concurrent state machine verified from `MultiUploader` /
 * `BdhDataSliceUploader` / `BdhChannelMgr` / `BdhHoleQueryer`:
 * 1. **Phase 1 (Slice 0 exclusive probe)**: sends slice 0 alone so the server can short-circuit
 *    instant-upload (`SegHead.flag == 1`), report resume offset (`RespDataHighwayHead.range`),
 *    and assign sticky cache routing (`SegHead.cacheAddr` / `cachePort`).
 * 2. **Phase 2 (Middle slices `1 .. N-2` sliding-window parallel)**: uploads middle slices with
 *    bounded concurrency (`Semaphore`, default 3) and official max window lead (`<= 10` pieces
 *    ahead of the highest contiguous completed piece), multi-IP load balancing & failover,
 *    monotonic `seq` verification, and per-slice retry with `delayTime` backoff.
 * 3. **Phase 3 (Final slice `N-1` exclusive barrier)**: waits until all earlier slices `0 .. N-2`
 *    complete, then uploads the final slice alone (`bEnableTailSliceSerial = true`).
 * 4. **Recovery & Hole Query**: handles server session resets (`isReset != 0`) and falls back to
 *    `PicUp.QueryOffset` hole query if all pieces succeed without `SegHead.flag == 1`.
 */
internal class HighwayContext(
    private val client: AcidifyClient<*>,
) {
    private val logger: Logger = client.createLogger("HighwayContext")
    private val sessionMutex = Mutex()
    private var servers: List<Pair<String, Int>> = emptyList()
    private var sigSession: ByteArray = ByteArray(0)

    companion object {
        const val MAX_BLOCK_SIZE = 1024 * 1024 // 1MB
        private const val CUSTOM_FACE_BLOCK_SIZE = 512 * 1024 // 512KB
        private const val DEFAULT_APP_ID = 1600001604
        const val DEFAULT_CONCURRENCY = 3
        const val MAX_CONCURRENCY = 5
        const val MAX_WINDOW_DIFF = 10
        const val DEFAULT_MAX_SLICE_RETRIES = 3
        const val DEFAULT_MAX_RESETS = 5
        const val DEFAULT_MAX_HOLE_QUERIES = 3
        const val DEFAULT_UPLOAD_TIMEOUT_MS = 1200_000L // 1200 seconds
        const val DEFAULT_CHUNK_TIMEOUT_MS = 60_000L // 60 seconds
        private const val INITIAL_RETRY_BACKOFF_MS = 500L
        private const val MAX_RETRY_BACKOFF_MS = 10_000L
        private const val SKIP_BUFFER_SIZE = 64 * 1024
        private const val ERR_OVER_WINDOW_1 = 102902 // 0x191f6
        private const val ERR_OVER_WINDOW_2 = 302902 // 0x49f36
        private const val USER_AGENT = "Mozilla/5.0 (compatible; MSIE 10.0; Windows NT 6.2)"
    }

    internal class HighwaySessionInfo(
        val servers: List<Pair<String, Int>>,
        val sigSession: ByteArray,
    )

    private class HighwaySliceFailureException(
        message: String,
        val retryable: Boolean,
        val delayMs: Long = 0L,
        cause: Throwable? = null,
    ) : IllegalStateException(message, cause)

    private class HighwayResetSignal(
        message: String,
    ) : Exception(message)

    internal suspend fun prepare() {
        sessionMutex.withLock {
            fetchHighwaySessionLocked()
        }
    }

    internal suspend fun clear() {
        sessionMutex.withLock {
            servers = emptyList()
            sigSession = ByteArray(0)
        }
    }

    private suspend fun ensureSession(): HighwaySessionInfo = sessionMutex.withLock {
        if (servers.isNotEmpty() && sigSession.isNotEmpty()) {
            HighwaySessionInfo(servers, sigSession)
        } else {
            fetchHighwaySessionLocked()
        }
    }

    private suspend fun fetchHighwaySessionLocked(): HighwaySessionInfo {
        val highwayInfo = client.callService(FetchHighwayInfo)
        val serverList = highwayInfo.servers[1].orEmpty()
        if (serverList.isEmpty()) {
            error("No Highway server available for service type 1")
        }
        servers = serverList
        sigSession = highwayInfo.sigSession
        val first = serverList.first()
        logger.d { "Configured Highway servers (${serverList.size}): primary=${first.first}:${first.second}" }
        return HighwaySessionInfo(serverList, highwayInfo.sigSession)
    }

    private suspend fun upload(
        cmd: Int,
        source: MediaSource,
        dataSize: Long,
        md5: ByteArray,
        extendInfo: ByteArray,
        serviceTicket: ByteArray? = null,
        loginSig: ByteArray = ByteArray(0),
        appId: Int = DEFAULT_APP_ID,
        blockSize: Int = MAX_BLOCK_SIZE,
        concurrency: Int = DEFAULT_CONCURRENCY,
        timeout: Long = DEFAULT_UPLOAD_TIMEOUT_MS,
        chunkTimeout: Long = DEFAULT_CHUNK_TIMEOUT_MS,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val sessionInfo = ensureSession()
        uploadWithTransport(
            servers = sessionInfo.servers,
            sigSession = serviceTicket ?: sessionInfo.sigSession,
            cmd = cmd,
            source = source,
            dataSize = dataSize,
            md5 = md5,
            extendInfo = extendInfo,
            loginSig = loginSig,
            appId = appId,
            blockSize = blockSize,
            concurrency = concurrency,
            maxSliceRetries = DEFAULT_MAX_SLICE_RETRIES,
            maxResets = DEFAULT_MAX_RESETS,
            maxHoleQueries = DEFAULT_MAX_HOLE_QUERIES,
            timeout = timeout,
            chunkTimeout = chunkTimeout,
            onProgress = onProgress,
            transport = ::postHighwayHttp,
        )
    }

    internal suspend fun uploadWithTransport(
        servers: List<Pair<String, Int>>,
        sigSession: ByteArray,
        cmd: Int,
        source: MediaSource,
        dataSize: Long,
        md5: ByteArray,
        extendInfo: ByteArray,
        loginSig: ByteArray = ByteArray(0),
        appId: Int = DEFAULT_APP_ID,
        blockSize: Int = MAX_BLOCK_SIZE,
        concurrency: Int = DEFAULT_CONCURRENCY,
        maxSliceRetries: Int = DEFAULT_MAX_SLICE_RETRIES,
        maxResets: Int = DEFAULT_MAX_RESETS,
        maxHoleQueries: Int = DEFAULT_MAX_HOLE_QUERIES,
        timeout: Long = DEFAULT_UPLOAD_TIMEOUT_MS,
        chunkTimeout: Long = DEFAULT_CHUNK_TIMEOUT_MS,
        onProgress: ((Long, Long) -> Unit)? = null,
        transport: suspend (host: String, port: Int, frame: ByteArray, chunkTimeoutMs: Long) -> ByteArray,
    ) {
        require(servers.isNotEmpty()) { "Highway server list must not be empty" }
        require(blockSize > 0) { "Highway blockSize must be positive: $blockSize" }
        if (dataSize <= 0L) {
            return
        }

        val session = HttpSession(
            uin = client.uin,
            logger = logger,
            servers = servers,
            sigSession = sigSession,
            cmd = cmd,
            source = source,
            dataSize = dataSize,
            md5 = md5,
            extendInfo = extendInfo,
            loginSig = loginSig,
            appId = appId,
            blockSize = blockSize,
            concurrency = concurrency.coerceIn(1, MAX_CONCURRENCY),
            maxSliceRetries = maxSliceRetries.coerceAtLeast(0),
            maxResets = maxResets.coerceAtLeast(0),
            maxHoleQueries = maxHoleQueries.coerceAtLeast(0),
            chunkTimeoutMs = chunkTimeout,
            onProgress = onProgress,
            transport = transport,
        )
        try {
            withTimeout(timeout.milliseconds) {
                session.upload()
            }
        } catch (_: TimeoutCancellationException) {
            throw Exception("Highway upload timed out (${timeout / 1000}s)")
        }
    }

    private suspend fun postHighwayHttp(
        host: String,
        port: Int,
        frame: ByteArray,
        chunkTimeoutMs: Long,
    ): ByteArray {
        val serverUrl = "http://$host:$port/cgi-bin/httpconn?htcmd=0x6FF0087&uin=${client.uin}"
        return withTimeout(chunkTimeoutMs.milliseconds) {
            val response = client.httpClient.post(serverUrl) {
                headers {
                    append(HttpHeaders.Connection, "Keep-Alive")
                    append(HttpHeaders.AcceptEncoding, "identity")
                    append(HttpHeaders.UserAgent, USER_AGENT)
                    append(HttpHeaders.ContentLength, frame.size.toString())
                }
                setBody(frame)
            }
            if (response.status.value !in 200..299) {
                throw HighwaySliceFailureException(
                    message = "Highway HTTP error ${response.status.value} ${response.status.description}",
                    retryable = true,
                )
            }
            response.readRawBytes()
        }
    }

    internal suspend fun uploadImage(
        imageSource: MediaSource,
        imageSize: Long,
        imageMd5: ByteArray,
        imageSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val cmd = if (messageScene == MessageScene.FRIEND) 1003 else 1004
        upload(
            cmd = cmd,
            source = imageSource,
            dataSize = imageSize,
            md5 = imageMd5,
            extendInfo = buildExtendInfo(uploadResp, imageSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadRecord(
        recordSource: MediaSource,
        recordSize: Long,
        recordMd5: ByteArray,
        recordSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1007 else 1008,
            source = recordSource,
            dataSize = recordSize,
            md5 = recordMd5,
            extendInfo = buildExtendInfo(uploadResp, recordSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadVideo(
        videoSource: MediaSource,
        videoSize: Long,
        videoMd5: ByteArray,
        videoSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1001 else 1005,
            source = videoSource,
            dataSize = videoSize,
            md5 = videoMd5,
            extendInfo = buildExtendInfo(uploadResp, videoSha1),
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadVideoThumbnail(
        thumbnailSource: MediaSource,
        thumbnailSize: Long,
        thumbnailMd5: ByteArray,
        thumbnailSha1: ByteArray,
        uploadResp: UploadResp,
        messageScene: MessageScene,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        upload(
            cmd = if (messageScene == MessageScene.FRIEND) 1002 else 1006,
            source = thumbnailSource,
            dataSize = thumbnailSize,
            md5 = thumbnailMd5,
            extendInfo = buildExtendInfo(uploadResp, thumbnailSha1, subFileInfoIdx = 0),
            onProgress = onProgress,
        )
    }

    private fun buildExtendInfo(
        uploadResp: UploadResp,
        sha1: ByteArray,
        subFileInfoIdx: Int? = null,
    ): ByteArray {
        val msgInfo = uploadResp.msgInfoBuf.pbDecode<MsgInfo>()
        val msgInfoBodyList: List<MsgInfoBody> = msgInfo.msgInfoBody
        val index = msgInfoBodyList[0].index
        val subFileInfo = subFileInfoIdx?.let { uploadResp.subFileInfos.getOrNull(it) }
        val ipv4s = subFileInfo?.iPv4s ?: uploadResp.iPv4s

        return NTV2RichMediaHighwayExt(
            fileUuid = index.fileUuid,
            uKey = subFileInfo?.uKey ?: uploadResp.uKey,
            network = NTHighwayNetwork(
                iPv4s = ipv4s.map { ipv4 ->
                    NTHighwayIPv4(
                        domain = NTHighwayDomain(
                            isEnable = true,
                            iP = ipv4.outIP.toIpString(),
                        ),
                        port = ipv4.outPort,
                    )
                },
            ),
            msgInfoBody = msgInfoBodyList,
            blockSize = MAX_BLOCK_SIZE,
            hash = NTHighwayHash(
                fileSha1 = listOf(sha1),
            ),
        ).pbEncode()
    }

    internal suspend fun uploadAvatar(
        imageSource: MediaSource,
        imageMd5: ByteArray,
    ) {
        upload(90, imageSource, imageSource.size, imageMd5, ByteArray(0))
    }

    internal suspend fun uploadGroupAvatar(
        groupUin: Long,
        imageSource: MediaSource,
        imageMd5: ByteArray,
    ) {
        val extra = GroupAvatarExtra(
            type = 101,
            groupUin = groupUin,
            field3 = GroupAvatarExtraField3(field1 = 1),
            field5 = 3,
            field6 = 1,
        ).pbEncode()
        upload(3000, imageSource, imageSource.size, imageMd5, extra)
    }

    internal suspend fun uploadCustomFace(
        imageSource: MediaSource,
        imageSize: Long,
        imageMd5: ByteArray,
        upUkey: ByteArray,
        svrResId: String,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val ext = FavEmojiBdhExtInfo(svrResId = svrResId).pbEncode()
        upload(
            cmd = 9,
            source = imageSource,
            dataSize = imageSize,
            md5 = imageMd5,
            extendInfo = ext,
            serviceTicket = upUkey,
            loginSig = client.session.a2,
            appId = client.appInfo.subAppId,
            blockSize = CUSTOM_FACE_BLOCK_SIZE,
            onProgress = onProgress,
        )
    }

    internal suspend fun uploadPrivateFile(
        receiverUin: Long,
        fileName: String,
        fileSource: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        fileSha1: ByteArray,
        md510M: ByteArray,
        fileTriSha1: ByteArray,
        fileId: String,
        uploadKey: ByteArray,
        uploadIpAndPorts: List<Pair<String, Int>>,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val ext = FileUploadExt(
            unknown1 = 100,
            unknown2 = 1,
            unknown3 = 0,
            entry = FileUploadEntry(
                busiBuff = ExcitingBusiInfo(
                    senderUin = client.uin,
                    receiverUin = receiverUin,
                ),
                fileEntry = ExcitingFileEntry(
                    fileSize = fileSize,
                    md5 = fileMd5,
                    checkKey = fileSha1,
                    md510M = md510M,
                    sha3 = fileTriSha1,
                    fileId = fileId,
                    uploadKey = uploadKey,
                ),
                clientInfo = ExcitingClientInfo(
                    clientType = 3,
                    appId = "100",
                    terminalType = 3,
                    clientVer = "1.1.1",
                    unknown = 4,
                ),
                fileNameInfo = ExcitingFileNameInfo(
                    fileName = fileName,
                ),
                host = ExcitingHostConfig(
                    hosts = uploadIpAndPorts.map { (uploadIp, uploadPort) ->
                        ExcitingHostInfo(
                            url = ExcitingUrlInfo(
                                unknown = 1,
                                host = uploadIp,
                            ),
                            port = uploadPort,
                        )
                    },
                ),
            ),
            unknown200 = 1,
        ).pbEncode()

        upload(95, fileSource, fileSize, fileMd5, ext, onProgress = onProgress)
    }

    internal suspend fun uploadGroupFile(
        senderUin: Long,
        groupUin: Long,
        fileName: String,
        fileSource: MediaSource,
        fileSize: Long,
        fileMd5: ByteArray,
        md510M: ByteArray,
        fileId: String,
        fileKey: ByteArray,
        checkKey: ByteArray,
        uploadIp: String,
        uploadPort: Int,
        onProgress: ((Long, Long) -> Unit)? = null,
    ) {
        val ext = FileUploadExt(
            unknown1 = 100,
            unknown2 = 1,
            entry = FileUploadEntry(
                busiBuff = ExcitingBusiInfo(
                    senderUin = senderUin,
                    receiverUin = groupUin,
                    groupCode = groupUin,
                ),
                fileEntry = ExcitingFileEntry(
                    fileSize = fileSize,
                    md5 = fileMd5,
                    checkKey = fileKey,
                    md510M = md510M,
                    fileId = fileId,
                    uploadKey = checkKey,
                ),
                clientInfo = ExcitingClientInfo(
                    clientType = 3,
                    appId = "100",
                    terminalType = 3,
                    clientVer = "1.1.1",
                    unknown = 4,
                ),
                fileNameInfo = ExcitingFileNameInfo(
                    fileName = fileName,
                ),
                host = ExcitingHostConfig(
                    hosts = listOf(
                        ExcitingHostInfo(
                            url = ExcitingUrlInfo(
                                unknown = 1,
                                host = uploadIp,
                            ),
                            port = uploadPort,
                        ),
                    ),
                ),
            ),
        ).pbEncode()

        upload(71, fileSource, fileSize, fileMd5, ext, onProgress = onProgress)
    }

    private class HostSlot(
        val host: String,
        val port: Int,
        var runningCount: Int = 0,
        var errorCount: Int = 0,
    )

    private class HttpSession(
        private val uin: Long,
        private val logger: Logger,
        servers: List<Pair<String, Int>>,
        private val sigSession: ByteArray,
        private val cmd: Int,
        private val source: MediaSource,
        private val dataSize: Long,
        private val md5: ByteArray,
        private val extendInfo: ByteArray,
        private val loginSig: ByteArray,
        private val appId: Int,
        private val blockSize: Int,
        private val concurrency: Int,
        private val maxSliceRetries: Int,
        private val maxResets: Int,
        private val maxHoleQueries: Int,
        private val chunkTimeoutMs: Long,
        private val onProgress: ((Long, Long) -> Unit)?,
        private val transport: suspend (host: String, port: Int, frame: ByteArray, chunkTimeoutMs: Long) -> ByteArray,
    ) {
        private val totalPieces: Int = ((dataSize + blockSize.toLong() - 1L) / blockSize.toLong()).toInt()
        private val stateMutex = Mutex()
        private val progressMutex = Mutex()
        private val hostSlots: List<HostSlot> = servers.map { (host, port) -> HostSlot(host, port) }
        private val donePieces = BooleanArray(totalPieces)
        private val windowWakeup = Channel<Unit>(Channel.CONFLATED)

        private var nextSeq: Int = 0
        private var cacheAddr: Int = 0
        private var cachePort: Int = 0
        private var fileFinished: Boolean = false
        private var resetRequested: Boolean = false
        private var resetCount: Int = 0
        private var holeQueryCount: Int = 0
        private var reportedBytes: Long = 0L
        private var invokedProgressBytes: Long = 0L

        private fun pieceLengthOf(pieceIndex: Int): Int {
            val offset = pieceIndex.toLong() * blockSize.toLong()
            return minOf(blockSize.toLong(), dataSize - offset).toInt()
        }

        private fun contiguousDoneIndexLocked(): Int {
            var idx = -1
            while (idx + 1 < totalPieces && donePieces[idx + 1]) {
                idx++
            }
            return idx
        }

        private suspend fun acquireHost(): HostSlot = stateMutex.withLock {
            val chosen = hostSlots.minWith(
                compareBy<HostSlot> { it.errorCount }.thenBy { it.runningCount },
            )
            chosen.runningCount++
            chosen
        }

        private suspend fun releaseHost(slot: HostSlot, succeeded: Boolean) = stateMutex.withLock {
            slot.runningCount = (slot.runningCount - 1).coerceAtLeast(0)
            if (succeeded) {
                slot.errorCount = 0
            } else {
                slot.errorCount++
            }
        }

        private suspend fun allocateSeq(): Int = stateMutex.withLock {
            nextSeq = if (nextSeq == Int.MAX_VALUE) 1 else nextSeq + 1
            nextSeq
        }

        private suspend fun applySuccessResponse(
            pieceIndex: Int,
            headData: RespDataHighwayHead,
        ) {
            var progressBytesToReport: Long? = null
            stateMutex.withLock {
                if (pieceIndex in 0 until totalPieces) {
                    donePieces[pieceIndex] = true
                }

                // Update sticky cache node if requested or provided by server.
                val seg = headData.msgSegHead
                if (seg.updateCacheIp == 1 || (seg.cacheAddr != 0 && cacheAddr == 0)) {
                    cacheAddr = seg.cacheAddr
                    cachePort = seg.cachePort
                }

                // Sync server-reported contiguous range (SetRange).
                if (headData.range > 0L) {
                    val serverContinuePieces = if (headData.range >= dataSize) {
                        totalPieces
                    } else {
                        minOf((headData.range / blockSize.toLong()).toInt(), totalPieces)
                    }
                    for (i in 0 until serverContinuePieces) {
                        donePieces[i] = true
                    }
                }

                // SegHead.flag == 1 means server confirmed whole-file completion.
                if (seg.flag == 1) {
                    fileFinished = true
                    for (i in 0 until totalPieces) {
                        donePieces[i] = true
                    }
                }

                var completedBytes = 0L
                for (i in 0 until totalPieces) {
                    if (donePieces[i]) {
                        completedBytes += pieceLengthOf(i).toLong()
                    }
                }
                completedBytes = completedBytes.coerceAtMost(dataSize)
                if (completedBytes > reportedBytes) {
                    reportedBytes = completedBytes
                    progressBytesToReport = completedBytes
                }
            }
            windowWakeup.trySend(Unit)

            progressBytesToReport?.let { uploaded ->
                progressMutex.withLock {
                    if (uploaded > invokedProgressBytes) {
                        invokedProgressBytes = uploaded
                        val progress = uploaded * 100L / dataSize
                        logger.v { "Highway upload progress: $progress% ($uploaded/$dataSize)" }
                        onProgress?.invoke(uploaded, dataSize)
                    }
                }
            }
        }

        private suspend fun waitForWindowSlot(pieceIndex: Int): Boolean {
            while (true) {
                val shouldProceed = stateMutex.withLock {
                    if (fileFinished || resetRequested || donePieces[pieceIndex]) {
                        return false
                    }
                    val continueDone = contiguousDoneIndexLocked()
                    (pieceIndex - continueDone) <= MAX_WINDOW_DIFF
                }
                if (shouldProceed) {
                    return true
                }
                windowWakeup.receive()
            }
        }

        suspend fun upload() {
            while (true) {
                val alreadyFinished = stateMutex.withLock { fileFinished }
                if (alreadyFinished) {
                    return
                }

                val triggeredReset = runUploadPass()
                if (triggeredReset) {
                    stateMutex.withLock {
                        resetCount++
                        if (resetCount > maxResets) {
                            throw Exception("[Highway] Server requested session reset too many times ($resetCount/$maxResets)")
                        }
                        for (i in 0 until totalPieces) {
                            donePieces[i] = false
                        }
                        cacheAddr = 0
                        cachePort = 0
                        resetRequested = false
                    }
                    logger.w { "Highway server requested session reset ($resetCount/$maxResets), restarting from slice 0" }
                    continue
                }

                val finishedNow = stateMutex.withLock { fileFinished }
                if (finishedNow) {
                    return
                }

                // Single-slice uploads do not need an extra QueryOffset round-trip when errorCode == 0.
                if (totalPieces == 1) {
                    return
                }

                // All pieces have been sent with errorCode == 0, but server hasn't returned flag == 1 yet.
                // Follow official MultiUploader::ProcessPieceSuc -> QueryHole (PicUp.QueryOffset).
                val canQueryHole = stateMutex.withLock { holeQueryCount < maxHoleQueries }
                if (!canQueryHole) {
                    logger.w { "Highway reached max hole queries ($maxHoleQueries) with all pieces acknowledged; finishing" }
                    return
                }

                val holeOutcome = queryServerHoles()
                when (holeOutcome) {
                    HoleQueryOutcome.Completed -> return
                    HoleQueryOutcome.ResetRequested -> {
                        stateMutex.withLock {
                            resetCount++
                            if (resetCount > maxResets) {
                                throw Exception("[Highway] Server requested session reset during QueryOffset ($resetCount/$maxResets)")
                            }
                            for (i in 0 until totalPieces) {
                                donePieces[i] = false
                            }
                            cacheAddr = 0
                            cachePort = 0
                            resetRequested = false
                        }
                        logger.w { "Highway QueryOffset requested reset ($resetCount/$maxResets), restarting from slice 0" }
                    }
                    HoleQueryOutcome.HasHoles -> {
                        // Next loop iteration will selectively re-upload only the reopened hole pieces.
                    }
                }
            }
        }

        private suspend fun runUploadPass(): Boolean {
            val discardBuffer = ByteArray(SKIP_BUFFER_SIZE)
            try {
                source.openAsyncReader().use { reader ->
                    val lastIndex = totalPieces - 1

                    // Phase 1: Slice 0 exclusive probe (skipped on hole-repair pass if slice 0 is already done).
                    val needSlice0 = stateMutex.withLock { !fileFinished && !donePieces[0] }
                    val slice0Len = pieceLengthOf(0)
                    if (needSlice0) {
                        val slice0Data = ByteArray(slice0Len)
                        reader.readFully(slice0Data)
                        uploadBlockWithRetry(pieceIndex = 0, block = slice0Data)
                    } else {
                        reader.skipFully(slice0Len.toLong(), discardBuffer)
                    }

                    if (totalPieces == 1) {
                        return stateMutex.withLock { resetRequested }
                    }

                    val stopAfterFirst = stateMutex.withLock { fileFinished || resetRequested }
                    if (stopAfterFirst) {
                        return stateMutex.withLock { resetRequested }
                    }

                    // Phase 2: Middle slices 1 .. N-2 with bounded concurrency and <= 10-piece sliding window.
                    if (lastIndex > 1) {
                        val semaphore = Semaphore(concurrency)
                        coroutineScope {
                            for (pieceIndex in 1 until lastIndex) {
                                val chunkLen = pieceLengthOf(pieceIndex)
                                val skipNow = stateMutex.withLock {
                                    fileFinished || resetRequested || donePieces[pieceIndex]
                                }
                                if (skipNow) {
                                    if (stateMutex.withLock { fileFinished || resetRequested }) {
                                        break
                                    }
                                    reader.skipFully(chunkLen.toLong(), discardBuffer)
                                    continue
                                }

                                // Enforce official sliding window (nextPiece - continueDoneIndex <= 10).
                                if (!waitForWindowSlot(pieceIndex)) {
                                    if (stateMutex.withLock { fileFinished || resetRequested }) {
                                        break
                                    }
                                    reader.skipFully(chunkLen.toLong(), discardBuffer)
                                    continue
                                }

                                semaphore.acquire()
                                val chunkData = try {
                                    val skipAfterPermit = stateMutex.withLock {
                                        fileFinished || resetRequested || donePieces[pieceIndex]
                                    }
                                    if (skipAfterPermit) {
                                        semaphore.release()
                                        if (stateMutex.withLock { fileFinished || resetRequested }) {
                                            break
                                        }
                                        reader.skipFully(chunkLen.toLong(), discardBuffer)
                                        continue
                                    }
                                    ByteArray(chunkLen).also { reader.readFully(it) }
                                } catch (e: Throwable) {
                                    semaphore.release()
                                    throw e
                                }

                                launch {
                                    try {
                                        uploadBlockWithRetry(pieceIndex = pieceIndex, block = chunkData)
                                    } finally {
                                        semaphore.release()
                                    }
                                }
                            }
                        }
                    }

                    val stopBeforeTail = stateMutex.withLock { fileFinished || resetRequested }
                    if (stopBeforeTail) {
                        return stateMutex.withLock { resetRequested }
                    }

                    // Phase 3: Final slice N-1 exclusive barrier (bEnableTailSliceSerial = true).
                    val needTail = stateMutex.withLock {
                        !fileFinished && !resetRequested && !donePieces[lastIndex]
                    }
                    if (needTail) {
                        val tailLen = pieceLengthOf(lastIndex)
                        val tailData = ByteArray(tailLen)
                        reader.readFully(tailData)
                        uploadBlockWithRetry(pieceIndex = lastIndex, block = tailData)
                    }
                }
            } catch (_: HighwayResetSignal) {
                return true
            }
            return stateMutex.withLock { resetRequested }
        }

        private suspend fun uploadBlockWithRetry(pieceIndex: Int, block: ByteArray) {
            val offset = pieceIndex.toLong() * blockSize.toLong()
            val blockMd5 = block.md5()

            var attempt = 0
            while (true) {
                val shouldAbort = stateMutex.withLock { fileFinished || resetRequested }
                if (shouldAbort) {
                    if (stateMutex.withLock { resetRequested }) {
                        throw HighwayResetSignal("Reset requested by peer slice")
                    }
                    return
                }

                val reqSeq = allocateSeq()
                val (activeCacheAddr, activeCachePort) = stateMutex.withLock { cacheAddr to cachePort }
                val head = buildRequestHead(
                    command = "PicUp.DataUp",
                    seq = reqSeq,
                    retryTimes = attempt,
                    offset = offset,
                    bodyLength = block.size,
                    bodyMd5 = blockMd5,
                    cacheAddr = activeCacheAddr,
                    cachePort = activeCachePort,
                )
                val frame = packFrame(head, block)
                val hostSlot = acquireHost()
                var hostSucceeded = false

                try {
                    val rawResp = try {
                        transport(hostSlot.host, hostSlot.port, frame, chunkTimeoutMs)
                    } catch (e: TimeoutCancellationException) {
                        throw HighwaySliceFailureException(
                            message = "Highway slice $pieceIndex (offset=$offset) timed out (${chunkTimeoutMs / 1000}s)",
                            retryable = true,
                            cause = e,
                        )
                    } catch (e: HighwaySliceFailureException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        throw HighwaySliceFailureException(
                            message = "Highway slice $pieceIndex (offset=$offset) transport failed on ${hostSlot.host}:${hostSlot.port}: ${e.message}",
                            retryable = true,
                            cause = e,
                        )
                    }

                    val (responseHead, _) = try {
                        unpackFrame(rawResp)
                    } catch (e: Exception) {
                        throw HighwaySliceFailureException(
                            message = "Highway slice $pieceIndex invalid response frame: ${e.message}",
                            retryable = true,
                            cause = e,
                        )
                    }

                    val headData = try {
                        responseHead.pbDecode<RespDataHighwayHead>()
                    } catch (e: Exception) {
                        throw HighwaySliceFailureException(
                            message = "Highway slice $pieceIndex failed to decode RespDataHighwayHead: ${e.message}",
                            retryable = true,
                            cause = e,
                        )
                    }

                    val respSeq = headData.msgBaseHead.seq
                    if (respSeq != 0 && respSeq != reqSeq) {
                        throw HighwaySliceFailureException(
                            message = "Highway slice $pieceIndex seq mismatch: req=$reqSeq resp=$respSeq",
                            retryable = true,
                        )
                    }

                    if (headData.isReset != 0) {
                        hostSucceeded = true
                        stateMutex.withLock { resetRequested = true }
                        windowWakeup.trySend(Unit)
                        throw HighwayResetSignal("Highway server returned isReset=${headData.isReset} on slice $pieceIndex")
                    }

                    val errorCode = headData.errorCode
                    if (errorCode != 0) {
                        val isOverWindow = errorCode == ERR_OVER_WINDOW_1 || errorCode == ERR_OVER_WINDOW_2
                        val retryable = headData.allowRetry != 0 || isOverWindow
                        // Server-level rejection is not necessarily a dead host unless transport failed.
                        hostSucceeded = !retryable
                        throw HighwaySliceFailureException(
                            message = "[Highway] HTTP upload failed with code $errorCode (slice=$pieceIndex, allowRetry=${headData.allowRetry}, delayTime=${headData.delayTime})",
                            retryable = retryable,
                            delayMs = headData.delayTime.toLong().coerceAtLeast(0L),
                        )
                    }

                    hostSucceeded = true
                    logger.v {
                        "Highway slice $pieceIndex ack (seq=$reqSeq, range=${headData.range}, flag=${headData.msgSegHead.flag})"
                    }
                    applySuccessResponse(pieceIndex, headData)
                    return
                } catch (e: HighwayResetSignal) {
                    throw e
                } catch (e: HighwaySliceFailureException) {
                    currentCoroutineContext().ensureActive()
                    if (!e.retryable || attempt >= maxSliceRetries) {
                        logger.e(e) {
                            "Highway slice $pieceIndex (offset=$offset) failed permanently " +
                                "(attempt=$attempt/$maxSliceRetries, retryable=${e.retryable}): ${e.message}"
                        }
                        throw e
                    }
                    val backoffMs = computeRetryDelayMs(attempt, e.delayMs)
                    attempt++
                    logger.w {
                        "Highway slice $pieceIndex (offset=$offset) failed on ${hostSlot.host}:${hostSlot.port} " +
                            "(attempt $attempt/$maxSliceRetries), retrying in ${backoffMs}ms: ${e.message}"
                    }
                    delay(backoffMs)
                } finally {
                    releaseHost(hostSlot, hostSucceeded)
                }
            }
        }

        private enum class HoleQueryOutcome {
            Completed,
            HasHoles,
            ResetRequested,
        }

        private suspend fun queryServerHoles(): HoleQueryOutcome {
            val attemptNum = stateMutex.withLock {
                holeQueryCount++
                holeQueryCount
            }
            val reqSeq = allocateSeq()
            val (activeCacheAddr, activeCachePort) = stateMutex.withLock { cacheAddr to cachePort }
            val head = buildRequestHead(
                command = "PicUp.QueryOffset",
                seq = reqSeq,
                retryTimes = 0,
                offset = 0L,
                bodyLength = 0,
                bodyMd5 = ByteArray(0),
                cacheAddr = activeCacheAddr,
                cachePort = activeCachePort,
            )
            val frame = packFrame(head, ByteArray(0))
            val hostSlot = acquireHost()
            var hostSucceeded = false
            try {
                val rawResp = transport(hostSlot.host, hostSlot.port, frame, chunkTimeoutMs)
                val (responseHead, responseBody) = unpackFrame(rawResp)
                val headData = responseHead.pbDecode<RespDataHighwayHead>()
                hostSucceeded = true

                if (headData.isReset != 0) {
                    return HoleQueryOutcome.ResetRequested
                }
                if (headData.errorCode != 0) {
                    logger.w {
                        "Highway PicUp.QueryOffset returned errorCode=${headData.errorCode} " +
                            "(attempt=$attemptNum/$maxHoleQueries); treating all-acknowledged upload as complete"
                    }
                    return HoleQueryOutcome.Completed
                }
                if (headData.msgSegHead.flag == 1) {
                    stateMutex.withLock { fileFinished = true }
                    return HoleQueryOutcome.Completed
                }
                if (responseBody.isEmpty()) {
                    logger.v { "Highway PicUp.QueryOffset returned empty body; treating upload as complete" }
                    return HoleQueryOutcome.Completed
                }

                val holeRsp = responseBody.pbDecode<QueryHoleRspBody>().queryHoleRsp
                if (holeRsp.result != 0) {
                    logger.w {
                        "Highway PicUp.QueryOffset inner result=${holeRsp.result}; treating upload as complete"
                    }
                    return HoleQueryOutcome.Completed
                }
                if (holeRsp.compFlag || holeRsp.dataHole.isEmpty()) {
                    stateMutex.withLock { fileFinished = true }
                    return HoleQueryOutcome.Completed
                }

                // Mark pieces overlapping reported holes as incomplete for targeted repair pass.
                var reopened = 0
                stateMutex.withLock {
                    for (hole in holeRsp.dataHole) {
                        val startPos = hole.begin.coerceAtLeast(0L)
                        val endPos = hole.end.coerceAtMost(dataSize)
                        if (endPos <= startPos) continue
                        val startPiece = (startPos / blockSize.toLong()).toInt().coerceIn(0, totalPieces - 1)
                        val endPiece = ((endPos - 1L) / blockSize.toLong()).toInt().coerceIn(startPiece, totalPieces - 1)
                        for (p in startPiece..endPiece) {
                            if (donePieces[p]) {
                                donePieces[p] = false
                                reopened++
                            }
                        }
                    }
                }
                if (reopened == 0) {
                    return HoleQueryOutcome.Completed
                }
                logger.w {
                    "Highway PicUp.QueryOffset ($attemptNum/$maxHoleQueries) found ${holeRsp.dataHole.size} hole(s), " +
                        "re-uploading $reopened piece(s)"
                }
                return HoleQueryOutcome.HasHoles
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) {
                    "Highway PicUp.QueryOffset failed after all slices acknowledged: ${e.message}; treating upload as complete"
                }
                return HoleQueryOutcome.Completed
            } finally {
                releaseHost(hostSlot, hostSucceeded)
            }
        }

        private fun computeRetryDelayMs(attempt: Int, serverDelayMs: Long): Long {
            val exponential = INITIAL_RETRY_BACKOFF_MS shl attempt.coerceAtMost(4)
            return maxOf(exponential, serverDelayMs).coerceAtMost(MAX_RETRY_BACKOFF_MS)
        }

        private fun buildRequestHead(
            command: String,
            seq: Int,
            retryTimes: Int,
            offset: Long,
            bodyLength: Int,
            bodyMd5: ByteArray,
            cacheAddr: Int,
            cachePort: Int,
        ): ByteArray {
            return ReqDataHighwayHead(
                msgBaseHead = DataHighwayHead(
                    version = 1,
                    uin = uin.toString(),
                    command = command,
                    seq = seq,
                    retryTimes = retryTimes,
                    appId = appId,
                    dataFlag = 16,
                    commandId = cmd,
                ),
                msgSegHead = SegHead(
                    serviceId = 0,
                    filesize = dataSize,
                    dataOffset = offset,
                    dataLength = bodyLength,
                    serviceTicket = sigSession,
                    md5 = bodyMd5,
                    fileMd5 = md5,
                    cacheAddr = cacheAddr,
                    cachePort = cachePort,
                ),
                bytesReqExtendInfo = extendInfo,
                timestamp = 0L,
                msgLoginSigHead = LoginSigHead(
                    uint32LoginSigType = 8,
                    bytesLoginSig = loginSig,
                    appId = appId,
                ),
            ).pbEncode()
        }

        private fun packFrame(head: ByteArray, body: ByteArray): ByteArray = Buffer().apply {
            writeByte(0x28)
            writeInt(head.size)
            writeInt(body.size)
            write(head)
            write(body)
            writeByte(0x29)
        }.readByteArray()

        private fun unpackFrame(frame: ByteArray): Pair<ByteArray, ByteArray> {
            require(frame.size >= 10 && frame[0] == 0x28.toByte() && frame[frame.size - 1] == 0x29.toByte()) {
                "Invalid Highway frame"
            }

            val headLen = frame.readUInt32BE(1).toInt()
            val bodyLen = frame.readUInt32BE(5).toInt()
            require(headLen >= 0 && bodyLen >= 0 && 10L + headLen.toLong() + bodyLen.toLong() <= frame.size.toLong()) {
                "Invalid Highway frame lengths: head=$headLen body=$bodyLen total=${frame.size}"
            }
            val head = frame.copyOfRange(9, 9 + headLen)
            val body = frame.copyOfRange(9 + headLen, 9 + headLen + bodyLen)

            return head to body
        }

        private suspend fun AsyncMediaReader.skipFully(
            byteCount: Long,
            discardBuffer: ByteArray,
        ) {
            var remaining = byteCount
            while (remaining > 0L) {
                val toRead = minOf(remaining, discardBuffer.size.toLong()).toInt()
                readFully(discardBuffer, 0, toRead)
                remaining -= toRead.toLong()
            }
        }
    }
}

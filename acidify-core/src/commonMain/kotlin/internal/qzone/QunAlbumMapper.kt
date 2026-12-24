package org.ntqqrev.acidify.internal.qzone

import org.ntqqrev.acidify.internal.proto.qzone.*
import org.ntqqrev.acidify.model.album.*

internal fun QunRight.toModel(): GroupAlbumRights = GroupAlbumRights(
    rights = rights.map { GroupAlbumRight.fromRawValue(it) },
    normalUpload = normalUpload != 0L,
)

internal fun QunUser.toModel(): GroupAlbumUser = GroupAlbumUser(
    uin = uin.toLongOrNull() ?: dittoUin.toLongOrNull() ?: 0L,
    uid = uid,
    nickname = nick,
    portrait = portrait,
)

internal fun QunLbs.toModel(): GroupAlbumLbs = GroupAlbumLbs(
    location = location,
    address = address,
    latitude = gps?.lat ?: 0L,
    longitude = gps?.lon ?: 0L,
)

internal fun QunLike.toModel(): GroupAlbumLikeInfo = GroupAlbumLikeInfo(
    key = key,
    count = count,
    liked = liked != 0L,
)

internal fun QunSpecUrl.toModel(): GroupAlbumPicUrl? {
    val pic = url ?: return null
    if (pic.url.isBlank()) return null
    return GroupAlbumPicUrl(
        spec = GroupAlbumPhotoSpec.fromRawValue(spec),
        url = pic.url,
        width = pic.width,
        height = pic.height,
    )
}

internal fun PicUrl.toDefaultModel(): GroupAlbumPicUrl? {
    if (url.isBlank()) return null
    return GroupAlbumPicUrl(
        spec = GroupAlbumPhotoSpec.CURRENT,
        url = url,
        width = width,
        height = height,
    )
}

internal fun QunImage.toModel(): GroupAlbumImage = GroupAlbumImage(
    name = name,
    sloc = sloc,
    lloc = lloc,
    urls = photoUrl.mapNotNull { it.toModel() },
    defaultUrl = defaultUrl?.toDefaultModel(),
    isGif = isGif != 0L,
    hasRaw = hasRaw != 0L,
)

internal fun QunVideo.toModel(): GroupAlbumVideo = GroupAlbumVideo(
    id = id,
    url = url,
    cover = cover?.toModel(),
    width = width,
    height = height,
    duration = videoTime,
    urls = videoUrl.mapNotNull { it.toModel() },
)

internal fun QunMedia.toModel(): GroupAlbumMedia = GroupAlbumMedia(
    type = GroupAlbumMediaType.fromRawValue(type),
    image = image?.toModel(),
    video = video?.toModel(),
    desc = desc,
    lbs = lbs?.toModel(),
    uploader = uploader,
    uploadUser = uploadUser?.toModel(),
    batchId = batchId,
    uploadTime = uploadTime,
    uploadOrder = uploadOrder,
    shootTime = shootTime,
    like = like?.toModel(),
    commentCount = comment?.count ?: 0,
    isLivePhoto = isLivePhoto != 0L,
    clientKey = clientKey,
    fileSize = fileSize,
)

internal fun QunAlbumInfo.toModel(): GroupAlbum = GroupAlbum(
    albumId = albumId,
    owner = owner,
    name = name,
    desc = desc,
    createTime = createTime,
    modifyTime = modifyTime,
    lastUploadTime = lastUploadTime,
    uploadNumber = uploadNumber,
    cover = cover?.toModel(),
    creator = creator?.toModel(),
    topFlag = topFlag,
    allowShare = allowShare != 0L,
    sortType = sortType,
)

internal fun QunBatchInfo.toModel(): GroupAlbumBatch = GroupAlbumBatch(
    batchId = batchId,
    desc = desc,
    showTime = showTime,
    user = user?.toModel(),
    lbs = lbs?.toModel(),
    medias = medias.map { it.toModel() },
    originUploadNumber = originUploadNumber,
    uploadNumber = uploadNumber,
    subTitle = subTitle,
    dayTime = dayTime,
)

internal fun QunAlbumSummaryProto.toModel(): GroupAlbumSummary = GroupAlbumSummary(
    groupUin = qunId.toLongOrNull() ?: 0L,
    groupName = qunName,
    groupIconUrl = qunIconUrl,
    albumCount = albumNum,
    mediaCount = mediaNum,
    latestPromptText = latestPromptText,
    latestPromptUin = latestPromptUin.toLongOrNull() ?: 0L,
    recentMedias = mediaList.map { it.toModel() },
    unreadCount = unreadNum,
    isTopped = isTopped != 0L,
)

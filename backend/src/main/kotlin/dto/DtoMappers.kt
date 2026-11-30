package gg.pearl.dto

import gg.pearl.model.CommentUpdate
import gg.pearl.model.Comments
import gg.pearl.model.CreatePostCommand
import gg.pearl.model.Follows
import gg.pearl.model.Game
import gg.pearl.model.GameSearchEntry
import gg.pearl.model.GameUpdate
import gg.pearl.model.PageResult
import gg.pearl.model.Post
import gg.pearl.model.PostUpdate
import gg.pearl.model.User
import gg.pearl.model.UserUpdate

fun <T, R> PageResult<T>.toPageResponse(mapper: (T) -> R): PageResponse<R> = PageResponse(
    items = items.map(mapper),
    page = page,
    size = size,
    total = total,
    totalPages = totalPages
)

fun Game.toDTO(includeId: Boolean = true): GameDTO = GameDTO(
    id = if (includeId) id else null,
    externalId = externalId,
    cover = cover,
    summary = summary,
    platform = platform,
    name = name,
    developer = developer,
    meanScore = meanScore
)

fun GameSearchEntry.toDTO(): GameDTO = game.toDTO(includeId = isPersisted)

fun GameDTO.toDomain(): Game = if (id != null) {
    Game(
        id = id,
        externalId = externalId,
        cover = cover,
        summary = summary,
        platform = platform,
        name = name,
        developer = developer,
        meanScore = meanScore
    )
} else {
    Game(
        externalId = externalId,
        cover = cover,
        summary = summary,
        platform = platform,
        name = name,
        developer = developer,
        meanScore = meanScore
    )
}

fun UpdateGameDTO.toDomain(): GameUpdate = GameUpdate(
    externalId = externalId,
    cover = cover,
    summary = summary,
    platform = platform,
    name = name,
    developer = developer,
    meanScore = meanScore
)

fun User.toDTO(): UserDTO = UserDTO(
    id = id,
    name = name,
    password = password,
    email = email
)

fun UserDTO.toDomain(): User = if (id != null) {
    User(id = id, name = name, password = password, email = email)
} else {
    User(name = name, password = password, email = email)
}

fun UpdateUserDTO.toDomain(): UserUpdate = UserUpdate(
    name = name,
    email = email
)

fun Post.toDTO(): PostDTO = PostDTO(
    id = id,
    userId = userId,
    gameId = gameId,
    title = title,
    content = content,
    score = score
)

fun PostDTO.toCreateCommand(): CreatePostCommand = CreatePostCommand(
    userId = userId,
    gameId = gameId,
    externalGame = game?.toDomain(),
    title = title,
    content = content,
    score = score
)

fun UpdatePostDTO.toDomain(): PostUpdate = PostUpdate(
    title = title,
    content = content,
    score = score
)

fun Comments.toDTO(): CommentsDTO = CommentsDTO(
    id = id,
    userId = userId,
    postId = postId,
    content = content,
    isEdited = isEdited
)

fun CommentsDTO.toDomain(): Comments = if (id != null) {
    Comments(
        id = id,
        userId = userId,
        postId = postId,
        content = content,
        isEdited = isEdited
    )
} else {
    Comments(
        userId = userId,
        postId = postId,
        content = content,
        isEdited = isEdited
    )
}

fun UpdateCommentDTO.toDomain(): CommentUpdate = CommentUpdate(
    content = content
)

fun Follows.toDTO(): FollowsDTO = FollowsDTO(
    userFollowingId = userFollowingId,
    userFollowerId = userFollowerId
)

fun FollowsDTO.toDomain(): Follows = Follows(
    userFollowingId = userFollowingId,
    userFollowerId = userFollowerId
)

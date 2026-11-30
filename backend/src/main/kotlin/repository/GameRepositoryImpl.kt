package gg.pearl.repository

import gg.pearl.model.Game
import gg.pearl.model.GameUpdate
import gg.pearl.model.enums.Platform
import gg.pearl.repository.tables.GameDAO
import gg.pearl.repository.tables.GamePlatformsTable
import gg.pearl.repository.tables.GameTable
import gg.pearl.repository.tables.daoToModel
import gg.pearl.repository.tables.withTransaction
import org.jetbrains.exposed.sql.Op
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.greaterEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.SqlExpressionBuilder.like
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.batchInsert
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.selectAll
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

@OptIn(ExperimentalUuidApi::class)
class GameRepositoryImpl : GameRepository {

    private fun loadPlatforms(gameId: UUID): List<Platform> {
        return GamePlatformsTable
            .selectAll()
            .where { GamePlatformsTable.gameId eq gameId }
            .map { row -> Platform.valueOf(row[GamePlatformsTable.platform]) }
    }

    private fun insertGameInTransaction(game: Game): Game {
        val distinctPlatforms = game.platform.distinct()
        val entity = GameDAO.new {
            this.externalId = game.externalId
            this.cover = game.cover
            this.name = game.name
            this.summary = game.summary
            this.developer = game.developer
            this.meanScore = game.meanScore
        }
        if (distinctPlatforms.isNotEmpty()) {
            GamePlatformsTable.batchInsert(distinctPlatforms) { p ->
                this[GamePlatformsTable.gameId] = entity.id
                this[GamePlatformsTable.platform] = p.name
            }
        }
        return daoToModel(entity, distinctPlatforms)
    }

    override suspend fun getGames(
        name: String?,
        developer: String?,
        platform: Platform?,
        minScore: Double?,
        page: Int,
        size: Int
    ): Pair<List<Game>, Long> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val offset = ((safePage - 1).toLong() * safeSize)

        return withTransaction {
            val conditions = mutableListOf<Op<Boolean>>()
            if (!name.isNullOrBlank()) {
                conditions.add(GameTable.name.lowerCase() like "%${name.lowercase()}%")
            }
            if (!developer.isNullOrBlank()) {
                conditions.add(GameTable.developer.lowerCase() like "%${developer.lowercase()}%")
            }
            if (minScore != null) {
                conditions.add(GameTable.meanScore greaterEq minScore)
            }
            if (platform != null) {
                val matchingIds = GamePlatformsTable
                    .selectAll()
                    .where { GamePlatformsTable.platform eq platform.name }
                    .map { it[GamePlatformsTable.gameId].value }

                if (matchingIds.isEmpty()) {
                    return@withTransaction Pair(emptyList(), 0L)
                }
                conditions.add(GameTable.id inList matchingIds)
            }

            val query = if (conditions.isNotEmpty()) {
                val whereOp = conditions.reduce { acc, op -> acc and op }
                GameTable.selectAll().where { whereOp }
            } else {
                GameTable.selectAll()
            }

            val total = query.count()
            val games = query.limit(safeSize).offset(offset).map { row ->
                val gameId = row[GameTable.id].value
                Game(
                    id = gameId.toKotlinUuid(),
                    externalId = row[GameTable.externalId],
                    cover = row[GameTable.cover],
                    name = row[GameTable.name],
                    summary = row[GameTable.summary],
                    developer = row[GameTable.developer],
                    meanScore = row[GameTable.meanScore],
                    platform = loadPlatforms(gameId)
                )
            }
            Pair(games, total)
        }
    }

    override suspend fun getGameById(id: Uuid): Game? {
        return withTransaction {
            GameDAO.findById(id.toJavaUuid())?.let { dao ->
                daoToModel(dao, loadPlatforms(dao.id.value))
            }
        }
    }

    override suspend fun getGameByExternalId(externalId: Int): Game? {
        return withTransaction {
            GameDAO.find { GameTable.externalId eq externalId }.firstOrNull()?.let { dao ->
                daoToModel(dao, loadPlatforms(dao.id.value))
            }
        }
    }

    override suspend fun findOrCreateByExternalId(game: Game): Game {
        return withTransaction {
            if (game.externalId != null) {
                val existing = GameDAO.find { GameTable.externalId eq game.externalId }.firstOrNull()
                if (existing != null) {
                    return@withTransaction daoToModel(existing, loadPlatforms(existing.id.value))
                }
            }
            insertGameInTransaction(game)
        }
    }

    override suspend fun createGame(game: Game): Game? {
        return withTransaction {
            insertGameInTransaction(game)
        }
    }

    override suspend fun updateGame(id: Uuid, update: GameUpdate): Game? {
        return withTransaction {
            val javaUuid = id.toJavaUuid()
            val entity = GameDAO.findById(javaUuid) ?: return@withTransaction null

            update.externalId?.let { entity.externalId = it }
            update.cover?.let { entity.cover = it }
            update.name?.let { entity.name = it }
            update.summary?.let { entity.summary = it }
            update.developer?.let { entity.developer = it }
            update.meanScore?.let { entity.meanScore = it }

            if (update.platform != null) {
                GamePlatformsTable.deleteWhere { gameId eq javaUuid }
                val distinctPlatforms = update.platform.distinct()
                if (distinctPlatforms.isNotEmpty()) {
                    GamePlatformsTable.batchInsert(distinctPlatforms) { p ->
                        this[GamePlatformsTable.gameId] = entity.id
                        this[GamePlatformsTable.platform] = p.name
                    }
                }
            }

            daoToModel(entity, loadPlatforms(javaUuid))
        }
    }

    override suspend fun deleteGame(id: Uuid): Boolean {
        return withTransaction {
            val entity = GameDAO.findById(id.toJavaUuid()) ?: return@withTransaction false
            entity.delete()
            true
        }
    }
}

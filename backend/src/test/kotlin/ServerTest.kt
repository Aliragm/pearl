package gg.pearl

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerTest {

    @Test
    fun `test root endpoint`() = testApplication {
        configure()
        assertEquals(HttpStatusCode.OK, client.get("/").status)
    }

    @Test
    fun `test health endpoint`() = testApplication {
        configure()
        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("UP"))
    }

    @Test
    fun `test generated OpenAPI documentation and Swagger UI endpoints`() = testApplication {
        configure()

        val swaggerResponse = client.get("/swagger")
        assertEquals(HttpStatusCode.OK, swaggerResponse.status)

        val specResponse = client.get("/swagger/documentation.yaml")
        assertEquals(HttpStatusCode.OK, specResponse.status)
        val yaml = specResponse.bodyAsText()
        assertTrue(yaml.contains("Pearl.gg API"), "OpenAPI spec missing API title")
        assertTrue(yaml.contains("/users:"), "OpenAPI spec missing /users")
        assertTrue(yaml.contains("/games:"), "OpenAPI spec missing /games")
        assertTrue(yaml.contains("/games/search:"), "OpenAPI spec missing /games/search")
        assertTrue(yaml.contains("/posts:"), "OpenAPI spec missing /posts")
        assertTrue(yaml.contains("/comments/"), "OpenAPI spec missing /comments")
        assertTrue(yaml.contains("/follows:"), "OpenAPI spec missing /follows")
        assertTrue(yaml.contains("/health:"), "OpenAPI spec missing /health")
        assertTrue(yaml.contains("ProblemDetails"), "OpenAPI spec missing ProblemDetails schema")
        assertTrue(yaml.contains("GameDTO"), "OpenAPI spec missing GameDTO schema")
        assertTrue(yaml.contains("PostDTO"), "OpenAPI spec missing PostDTO schema")
        assertTrue(yaml.contains("UserDTO"), "OpenAPI spec missing UserDTO schema")

        val noFollowClient = createClient { followRedirects = false }
        val redirectResponse = noFollowClient.get("/openapi")
        assertEquals(HttpStatusCode.Found, redirectResponse.status)
        assertEquals("/swagger/documentation.yaml", redirectResponse.headers[HttpHeaders.Location])
    }
}

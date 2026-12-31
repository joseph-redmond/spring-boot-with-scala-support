/*
 * Copyright and licensing information for this source file can be found in the
 * NOTICE and LICENSE files distributed with this project.
 */

package example.catalog

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.{HttpStatus, MediaType}
import org.springframework.web.client.RestClient
import java.nio.charset.StandardCharsets

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogApplicationTests:
  @Autowired
  var properties: CatalogProperties = null

  @LocalServerPort
  var port: Int = 0

  @Test
  def bindsDefaults(): Unit =
    assertThat(properties.name).isEqualTo("books")
    assertThat(properties.region.isEmpty).isTrue()
    assertThat(properties.pageSize).isEqualTo(20)

  @Test
  def createsBooksAndValidatesRequests(): Unit =
    val client = RestClient.create(s"http://localhost:$port")
    val response = client.post().uri("/books").contentType(MediaType.APPLICATION_JSON)
      .body(CreateBook("Dune")).retrieve().toEntity(classOf[Book])
    assertThat(response.getStatusCode).isEqualTo(HttpStatus.CREATED)
    assertThat(response.getBody).isEqualTo(Book("Dune", "books"))
    val invalid = client.post().uri("/books").contentType(MediaType.APPLICATION_JSON)
      .body(CreateBook("")).exchange((_, response) =>
        (response.getStatusCode, new String(response.getBody.readAllBytes(), StandardCharsets.UTF_8)))
    assertThat(invalid._1).isEqualTo(HttpStatus.BAD_REQUEST)
    assertThat(invalid._2).contains("A title is required")

  @Test
  def reportsHealth(): Unit =
    val response = RestClient.create(s"http://localhost:$port").get().uri("/actuator/health")
      .retrieve().body(classOf[String])
    assertThat(response).contains("UP")

  @Test
  def discoversApiController(): Unit =
    val response = RestClient.create(s"http://localhost:$port").get().uri("/api/test")
      .retrieve().toEntity(classOf[String])
    assertThat(response.getStatusCode).isEqualTo(HttpStatus.OK)
    assertThat(response.getBody).isEqualTo("ok")
    val hello = RestClient.create(s"http://localhost:$port").get().uri("/api/hello")
      .retrieve().body(classOf[String])
    assertThat(hello).isEqualTo("hello")

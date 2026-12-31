/*
 * Copyright and licensing information for this source file can be found in the
 * NOTICE and LICENSE files distributed with this project.
 */

package example.catalog

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.boot.context.properties.{ConfigurationProperties, EnableConfigurationProperties}
import org.springframework.context.annotation.{Bean, Configuration}
import org.springframework.context.event.EventListener
import org.springframework.http.{HttpStatus, ResponseEntity}
import org.springframework.stereotype.Service
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ServerWebInputException

@SpringBootApplication(proxyBeanMethods = false)
@EnableConfigurationProperties(Array(classOf[CatalogProperties]))
class CatalogApplication

object CatalogApplication:
  def main(args: Array[String]): Unit =
    val application = new SpringApplication(classOf[CatalogApplication])
    application.setMainApplicationClass(classOf[CatalogApplication])
    application.run(args*)

@ConfigurationProperties("catalog")
case class CatalogProperties(name: String, region: Option[String], pageSize: Int = 20)

case class CreateBook(@(NotBlank @scala.annotation.meta.param @scala.annotation.meta.field) title: String)
case class Book(title: String, catalog: String)
case class ApiError(message: String)

case class CatalogLabel(value: String)

@Configuration(proxyBeanMethods = false)
class CatalogConfiguration:
  @Bean
  def catalogLabel(properties: CatalogProperties): CatalogLabel = CatalogLabel(properties.name)

@Service
class CatalogService(label: CatalogLabel):
  def create(request: CreateBook): Book = Book(request.title, label.value)

@Service
class CatalogLifecycle:
  private val logger = org.slf4j.LoggerFactory.getLogger(classOf[CatalogLifecycle])

  @EventListener
  def ready(event: ApplicationReadyEvent): Unit = logger.info("Catalog application is ready")

@RestController
@RequestMapping(value = Array("/books"))
class CatalogController(service: CatalogService):
  @PostMapping
  def create(@Valid @RequestBody request: CreateBook): ResponseEntity[Book] =
    ResponseEntity.status(HttpStatus.CREATED).body(service.create(request))

@RestController
@RequestMapping(value = Array("/api"))
class ApiController:
  @GetMapping(value = Array("/test"))
  def test(): String = "ok"

  @GetMapping(value = Array("/hello"))
  def hello(): String = "hello"

@RestControllerAdvice
class CatalogErrors:
  @ExceptionHandler(value = Array(classOf[MethodArgumentNotValidException], classOf[ServerWebInputException]))
  def invalidRequest(): ResponseEntity[ApiError] =
    ResponseEntity.badRequest().body(ApiError("A title is required"))

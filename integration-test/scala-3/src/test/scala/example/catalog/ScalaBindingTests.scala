/*
 * Copyright and licensing information for this source file can be found in the
 * NOTICE and LICENSE files distributed with this project.
 */

package example.catalog

import scala.annotation.meta.param
import org.assertj.core.api.Assertions.{assertThat, assertThatThrownBy}
import org.junit.jupiter.api.Test
import org.springframework.boot.context.properties.bind.{BindElementType, Binder, DefaultValue}
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource

case class CollectionProperties(
    names: List[String],
    tags: Set[String],
    labels: Map[String, String],
    codes: Vector[String],
    @(BindElementType @param)(classOf[java.lang.Long]) limit: Option[Long])

case class ErasedProperties(limit: Option[Long])

case class Owner(name: String)

case class NestedProperties(owner: Option[Owner], owners: List[Owner], byName: Map[String, Owner])

case class DefaultProperties(
    name: String,
    @(DefaultValue @param)(Array("boot")) label: Option[String] = Some("scala"),
    count: Int = 5)

class ScalaBindingTests:
  @Test
  def bindsNestedCaseClasses(): Unit =
    val source = new MapConfigurationPropertySource(java.util.Map.of(
      "settings.owner.name", "Ada",
      "settings.owners[0].name", "Grace",
      "settings.by-name.editor.name", "Lin"))
    val settings = new Binder(source).bind("settings", classOf[NestedProperties]).get()
    assertThat(settings.owner).isEqualTo(Some(Owner("Ada")))
    assertThat(settings.owners).isEqualTo(List(Owner("Grace")))
    assertThat(settings.byName).isEqualTo(Map("editor" -> Owner("Lin")))

  @Test
  def bindsCollectionsAndExplicitTypeHints(): Unit =
    val source = new MapConfigurationPropertySource(java.util.Map.of(
      "settings.names[0]", "first",
      "settings.names[1]", "second",
      "settings.tags[0]", "fiction",
      "settings.labels.kind", "novel",
      "settings.codes[0]", "A",
      "settings.limit", "42"))
    val settings = new Binder(source).bind("settings", classOf[CollectionProperties]).get()
    assertThat(settings.names).isEqualTo(List("first", "second"))
    assertThat(settings.tags).isEqualTo(Set("fiction"))
    assertThat(settings.labels).isEqualTo(Map("kind" -> "novel"))
    assertThat(settings.codes).isEqualTo(Vector("A"))
    assertThat(settings.limit.get).isEqualTo(42L)

  @Test
  def reportsMissingTypeHintsForErasedValues(): Unit =
    val source = new MapConfigurationPropertySource(java.util.Map.of("settings.limit", "42"))
    assertThatThrownBy(() => new Binder(source).bind("settings", classOf[ErasedProperties]).get())
      .hasStackTraceContaining("Specify @BindElementType")

  @Test
  def bootDefaultsTakePrecedenceOverScalaDefaults(): Unit =
    val source = new MapConfigurationPropertySource(java.util.Map.of("settings.name", "catalog"))
    val settings = new Binder(source).bind("settings", classOf[DefaultProperties]).get()
    assertThat(settings.label).isEqualTo(Some("boot"))
    assertThat(settings.count).isEqualTo(5)

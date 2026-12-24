package id.laukpauk.data.remote

import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.data.model.delivery.DeliverySelection
import id.laukpauk.data.model.delivery.PlaceSuggestion
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.LowestPrice
import id.laukpauk.data.model.home.WalletInfo
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.model.product.UnitSheetData
import id.laukpauk.data.model.setting.BuyerSetting
import id.laukpauk.util.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier
import java.util.TreeSet
import java.util.zip.ZipFile

/** The app's Moshi setup ([ApiClient.createMoshi]) and the DTOs of data/model; [KotlinDtoTest] shows one in detail. */
class MoshiJsonTest {

    private val moshi = ApiClient.createMoshi()

    @Test
    fun untypedTreesAreWrittenAsTheyWereRead() {
        val json = """{"transaction_id":1500,"total":12.5,"ok":false,"xs":[1,2]}"""
        val tree = Json.parseObject(json)
        assertEquals(1500L, tree["transaction_id"])
        assertEquals("1500", Json.str(tree, "transaction_id"))
        assertEquals(json, Json.toJson(tree))
    }

    @Test
    fun aNotification() {
        val answer = parseJson<BuyerNotification.Single>(
            """{"data":{"id":"n7","subject":"Hi","read_at":"2026-12-10T10:00:00+07:00"}}""",
        )
        assertEquals("n7", answer.data!!.id)
        assertTrue(answer.data!!.isRead)
    }

    /** Every other class in data/model must be readable by Moshi: it needs `@JsonClass`. */
    @Test
    fun everyDtoHasAnAdapter() {
        val names = modelClassNames()
        // BuyerNotification proves the scan reaches the app's classes and not only the tests'
        assertTrue("model classes not found: $names", BuyerNotification::class.java.name in names)
        val dtos = names.map { Class.forName(it) }.filter { it.isDto() }
        val failures = dtos.mapNotNull { dto ->
            runCatching { moshi.adapter(dto).fromJson("{}") }.exceptionOrNull()?.let { "${dto.name}: $it" }
        }
        assertEquals(emptyList<String>(), failures)
        assertTrue(dtos.size > 50)
    }

    /** Classes of data/model the app builds itself and never reads from JSON or writes to it. */
    private val notJson = setOf<Class<*>>(
        BuyerSetting.Contact::class.java, Content::class.java, ContentItem::class.java, WalletInfo::class.java,
        UnitSheetData::class.java, LowestPrice::class.java, CheckoutInit::class.java, DeliverySchedule::class.java,
        DeliverySelection::class.java, PlaceSuggestion::class.java,
    )

    private fun Class<*>.isDto() = !isInterface && !Modifier.isAbstract(modifiers) && !isAnonymousClass &&
        (enclosingClass == null || Modifier.isStatic(modifiers)) && !Modifier.isPrivate(modifiers) &&
        !isKotlinObject() && this !in notJson

    /** A Kotlin `object`, such as the holders of the response envelopes. */
    private fun Class<*>.isKotlinObject() = declaredFields.any { it.name == "INSTANCE" && it.type == this }

    /**
     * The app's classes under id/laukpauk/data/model, from every entry of the class path. Leaves out what isn't a DTO:
     * tests, the adapters Moshi generates, and the classes the Kotlin compiler adds.
     */
    private fun modelClassNames(): Set<String> {
        val roots = System.getProperty("java.class.path")!!.split(File.pathSeparator).map(::File) +
            File(BuyerNotification::class.java.protectionDomain!!.codeSource.location.toURI())
        return roots.distinct().flatMap(::classFiles)
            .filter { it.startsWith("id/laukpauk/data/model/") && it.endsWith(".class") }
            .map { it.removeSuffix(".class").replace('/', '.') }
            .filterNot { name ->
                val topLevel = name.substringBefore('$')
                topLevel.endsWith("Test") || topLevel.endsWith("Kt") || name.endsWith("JsonAdapter") ||
                    name.endsWith("\$Companion")
            }
            .toCollection(TreeSet())
    }

    /** The files in a classes directory or a jar. */
    private fun classFiles(root: File): List<String> = when {
        root.isDirectory -> root.walk().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath }.toList()
        root.isFile && root.name.endsWith(".jar") -> ZipFile(root).use { jar -> jar.entries().toList().map { it.name } }
        else -> emptyList()
    }
}

package id.laukpauk.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.squareup.moshi.Json;
import com.squareup.moshi.Moshi;
import com.squareup.moshi.Types;

import org.junit.Test;

import java.io.File;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import id.laukpauk.data.model.checkout.CheckoutInit;
import id.laukpauk.data.model.delivery.DeliverySchedule;
import id.laukpauk.data.model.delivery.DeliverySelection;
import id.laukpauk.data.model.delivery.PlaceSuggestion;
import id.laukpauk.data.model.home.Content;
import id.laukpauk.data.model.home.ContentItem;
import id.laukpauk.data.model.home.WalletInfo;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.data.model.product.Product;
import id.laukpauk.data.model.product.UnitSheetData;
import id.laukpauk.data.model.setting.BuyerSetting;

/** The app's Moshi setup ({@link ApiClient#createMoshi()}) against the backend's loosely typed JSON. */
public class MoshiJsonTest {

    private final Moshi moshi = ApiClient.createMoshi();

    public static class Item {
        public boolean flag;
        public Boolean boxedFlag;
        public int count;
        public long id;
        public double price;
        public String text;
        @Json(name = "nama_lain") public String renamed;
        public Nested nested;
        public List<Nested> list;
        public Object raw;
    }

    public static class Nested {
        public String value;
    }

    private Item item(String json) throws Exception {
        return moshi.adapter(Item.class).fromJson(json);
    }

    @Test
    public void booleansAcceptNumbersAndStrings() throws Exception {
        assertTrue(item("{\"flag\":\"1\"}").flag);
        assertTrue(item("{\"flag\":1}").flag);
        assertTrue(item("{\"flag\":true}").flag);
        assertTrue(item("{\"flag\":\"true\"}").flag);
        assertFalse(item("{\"flag\":\"0\"}").flag);
        assertFalse(item("{\"flag\":null}").flag);
        assertNull(item("{\"boxedFlag\":null}").boxedFlag);
    }

    @Test
    public void numbersAcceptStringsAndEmpty() throws Exception {
        assertEquals(12, item("{\"count\":\"12\"}").count);
        assertEquals(12, item("{\"count\":12.0}").count);
        assertEquals(0, item("{\"count\":\"\"}").count);
        assertEquals(0, item("{\"count\":null}").count);
        assertEquals(9007199254740993L, item("{\"id\":\"9007199254740993\"}").id);
        assertEquals(1.5, item("{\"price\":\"1,5\"}").price, 0.0);
    }

    @Test
    public void stringsAcceptScalarsAndKeepJsonOfObjects() throws Exception {
        assertEquals("1500", item("{\"text\":1500}").text);
        assertEquals("true", item("{\"text\":true}").text);
        assertEquals("{\"a\":1}", item("{\"text\":{\"a\":1}}").text);
        assertEquals("x", item("{\"nama_lain\":\"x\"}").renamed);
    }

    @Test
    public void falseOrEmptyMeansNoObject() throws Exception {
        assertNull(item("{\"nested\":false}").nested);
        assertNull(item("{\"nested\":\"\"}").nested);
        assertNull(item("{\"list\":false}").list);
        assertEquals("v", item("{\"nested\":\"{\\\"value\\\":\\\"v\\\"}\"}").nested.value);
        assertEquals("w", item("{\"list\":[{\"value\":\"w\"}]}").list.get(0).value);
    }

    @Test
    public void untypedTreesKeepWholeNumbersWhole() throws Exception {
        Item i = item("{\"raw\":{\"transaction_id\":1500,\"total\":12.5,\"ok\":false,\"xs\":[1,2]}}");
        Map<String, Object> raw = id.laukpauk.util.Json.obj(i.raw);
        assertEquals(1500L, raw.get("transaction_id"));
        assertEquals(12.5, raw.get("total"));
        assertEquals(Boolean.FALSE, raw.get("ok"));
        assertEquals("{\"transaction_id\":1500,\"total\":12.5,\"ok\":false,\"xs\":[1,2]}",
                id.laukpauk.util.Json.toJson(raw));
        assertEquals("1500", id.laukpauk.util.Json.str(raw, "transaction_id"));

        Nested fromTree = moshi.adapter(Nested.class).fromJsonValue(id.laukpauk.util.Json.of("value", 1500L));
        assertEquals("1500", fromTree.value);
    }

    @Test
    public void appDtosRoundTrip() throws Exception {
        BuyerNotification.Single k = moshi.adapter(BuyerNotification.Single.class).fromJson(
                "{\"data\":{\"id\":\"n7\",\"subject\":\"Hi\",\"read_at\":\"2026-12-10T10:00:00+07:00\"}}");
        assertNotNull(k);
        assertEquals("n7", k.data.id);
        assertTrue(k.data.isRead());
    }

    /** Classes of data/model the app builds itself and never reads from JSON or writes to it. */
    private static final Set<Class<?>> NOT_JSON = new HashSet<>(Arrays.asList(
            BuyerSetting.Contact.class, Content.class, ContentItem.class, WalletInfo.class, Product.class,
            UnitSheetData.class, id.laukpauk.data.model.home.LowestPrice.class,
            id.laukpauk.data.model.product.LowestPrice.class, CheckoutInit.class, DeliverySchedule.class,
            DeliverySelection.class, PlaceSuggestion.class));

    /** Every other class in data/model must be readable by Moshi: a Kotlin one needs @JsonClass. */
    @Test
    public void everyDtoHasAnAdapter() throws Exception {
        Set<String> names = modelClassNames();
        // BuyerNotification proves the scan reaches the app's classes and not only the tests'
        assertTrue("model classes not found: " + names, names.contains(BuyerNotification.class.getName()));
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (String name : names) {
            Class<?> c = Class.forName(name);
            if (c.isInterface() || Modifier.isAbstract(c.getModifiers()) || c.isAnonymousClass()
                    || c.getEnclosingClass() != null && !Modifier.isStatic(c.getModifiers())
                    || Modifier.isPrivate(c.getModifiers()) || isKotlinObject(c) || NOT_JSON.contains(c)) {
                continue;
            }
            try {
                moshi.adapter(c).fromJson("{}");
                checked++;
            } catch (Exception | Error e) {
                failures.add(name + ": " + e);
            }
        }
        if (!failures.isEmpty()) {
            fail(String.join("\n", failures));
        }
        assertTrue(checked > 50);
    }

    /** A Kotlin {@code object}, such as the holders of the response envelopes. */
    private static boolean isKotlinObject(Class<?> c) {
        for (java.lang.reflect.Field f : c.getDeclaredFields()) {
            if (f.getName().equals("INSTANCE") && f.getType() == c) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void listTypes() throws Exception {
        List<Nested> l = moshi.<List<Nested>>adapter(Types.newParameterizedType(List.class, Nested.class))
                .fromJson("[{\"value\":\"a\"}]");
        assertEquals("a", l.get(0).value);
    }

    /**
     * The app's classes under id/laukpauk/data/model, from every entry of the class path: Java and Kotlin classes are
     * compiled to different directories. Leaves out what isn't a DTO: tests, the adapters Moshi generates, and the
     * classes the Kotlin compiler adds.
     */
    private static Set<String> modelClassNames() throws Exception {
        Set<File> roots = new LinkedHashSet<>();
        roots.add(new File(BuyerNotification.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            File root = new File(entry);
            if (root.isDirectory() || root.isFile() && entry.endsWith(".jar")) {
                roots.add(root);
            }
        }
        Set<String> names = new TreeSet<>();
        for (File root : roots) {
            for (String name : classNames(root)) {
                String topLevel = name.contains("$") ? name.substring(0, name.indexOf('$')) : name;
                if (!topLevel.endsWith("Test") && !topLevel.endsWith("Kt") && !name.endsWith("JsonAdapter")
                        && !name.endsWith("$Companion")) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    /** Classes under id/laukpauk/data/model, from a classes directory or a classes jar. */
    private static List<String> classNames(File root) throws java.io.IOException {
        final String prefix = "id/laukpauk/data/model/";
        List<String> out = new ArrayList<>();
        if (root.isFile()) {
            try (java.util.jar.JarFile jar = new java.util.jar.JarFile(root)) {
                java.util.Enumeration<java.util.jar.JarEntry> e = jar.entries();
                while (e.hasMoreElements()) {
                    String n = e.nextElement().getName();
                    if (n.startsWith(prefix) && n.endsWith(".class")) {
                        out.add(n.substring(0, n.length() - ".class".length()).replace('/', '.'));
                    }
                }
            }
            return out;
        }
        collect(root, new File(root, prefix), out);
        return out;
    }

    private static void collect(File root, File dir, List<String> out) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                collect(root, f, out);
            } else if (f.getName().endsWith(".class")) {
                String rel = root.toURI().relativize(f.toURI()).getPath();
                out.add(rel.substring(0, rel.length() - ".class".length()).replace('/', '.'));
            }
        }
    }
}

package id.laukpauk

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * Sends every connection to a closed local port, so that a test running the real [LaukpaukApp] never reaches the backend
 * of `laukpauk.properties`. Install it in `@BeforeClass`: the app creates its HTTP client before `@Before`.
 */
object NoNetwork : ProxySelector() {

    private val closed = listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 1)))

    fun install() = setDefault(this)

    override fun select(uri: URI?): List<Proxy> = closed

    override fun connectFailed(uri: URI?, address: SocketAddress?, e: IOException?) = Unit
}

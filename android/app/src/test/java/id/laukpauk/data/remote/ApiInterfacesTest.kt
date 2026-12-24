package id.laukpauk.data.remote

import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * Retrofit accepts every method of every API. It normally checks a method at its first call, so a mistake (a wildcard
 * in a body's type, a response without a JSON adapter) would only show when a buyer opens that screen.
 */
class ApiInterfacesTest {

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.test/v1/")
        .addConverterFactory(MoshiConverterFactory.create(ApiClient.createMoshi()).asLenient())
        .validateEagerly(true)
        .build()

    @Test
    fun everyMethodIsValid() {
        for (api in APIS) {
            retrofit.create(api)
        }
    }

    private companion object {
        val APIS = listOf(
            AccountApi::class.java, AddressApi::class.java, AuthApi::class.java, CartApi::class.java,
            CheckoutApi::class.java, DeliveryApi::class.java, EventApi::class.java, GiftApi::class.java,
            HomeApi::class.java, NotificationApi::class.java, PaymentApi::class.java, ProductApi::class.java,
            PromoApi::class.java, PushApi::class.java, RecipeApi::class.java, SearchApi::class.java,
            SettingApi::class.java, TransactionApi::class.java, UserApi::class.java, VoucherApi::class.java,
        )
    }
}

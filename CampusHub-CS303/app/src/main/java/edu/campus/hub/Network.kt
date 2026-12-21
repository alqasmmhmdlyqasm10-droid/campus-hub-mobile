package edu.campus.hub

import com.google.gson.*
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

typealias Row = JsonObject
val gson = Gson()
fun Row.s(k:String):String = get(k)?.takeUnless { it.isJsonNull }?.asString.orEmpty()
fun Row.n(k:String="id") = s(k).toIntOrNull() ?: 0
fun Row.obj(k:String):Row = getAsJsonObject(k)
fun JsonElement.rows() = if(isJsonArray) asJsonArray.map { it.asJsonObject } else listOf(asJsonObject)
typealias Fields = Map<String,Any?>

@JvmSuppressWildcards
interface CampusApi {
    @GET suspend fun get(@Url path:String): JsonElement
    @POST suspend fun post(@Url path:String,@Body body:Fields): Row
    @PUT suspend fun put(@Url path:String,@Body body:Fields): Row
    @DELETE suspend fun delete(@Url path:String): Row
    @GET suspend fun file(@Url path:String):ResponseBody
}

fun client(token:()->String): CampusApi {
    val http=OkHttpClient.Builder().followRedirects(false).retryOnConnectionFailure(false)
        .addInterceptor { chain ->
            val request=chain.request()
            require(request.url.toString().startsWith(BuildConfig.BASE_URL))
            val key=token()
            chain.proceed(if(key.isBlank()) request else request.newBuilder()
                .header("Authorization","Bearer $key").build())
        }.build()
    return Retrofit.Builder().validateEagerly(true).baseUrl(BuildConfig.BASE_URL).client(http)
        .addConverterFactory(GsonConverterFactory.create()).build().create(CampusApi::class.java)
}


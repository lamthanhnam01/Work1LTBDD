package com.example.api

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

// MODEL SẢN PHẨM
data class Product(
    val id: String,
    val name: String,
    val price: String,
    val image: String,
    val description: String
)

// API
object ApiService {

    private const val API_URL =
        "https://mock.apidog.com/m1/890655-872447-default/v2/product"

    suspend fun getProducts(): List<Product> {

        return withContext(Dispatchers.IO) {

            val connection =
                URL(API_URL).openConnection() as HttpURLConnection

            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    throw Exception("Lỗi HTTP: $responseCode")
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                parseProducts(response)

            } finally {
                connection.disconnect()
            }
        }
    }

    // ĐỌC JSON TRẢ VỀ TỪ API
    private fun parseProducts(json: String): List<Product> {

        val result = JSONTokener(json).nextValue()

        val array = when (result) {
            is JSONArray -> result

            is JSONObject -> {
                val data = result.optJSONArray("data")
                    ?: result.optJSONArray("products")
                    ?: result.optJSONArray("items")
                    ?: result.optJSONArray("result")

                if (data != null) {
                    data
                } else {
                    val nested = result.optJSONObject("data")
                    nested?.optJSONArray("products")
                        ?: nested?.optJSONArray("items")
                        ?: JSONArray().apply { put(result) }
                }
            }

            else -> JSONArray()
        }

        return List(array.length()) { index ->

            val item = array.getJSONObject(index)

            Product(
                id = item.getValue(
                    "id", "_id", "productId"
                ).ifEmpty { index.toString() },

                name = item.getValue(
                    "name", "title", "productName"
                ).ifEmpty { "Sản phẩm ${index + 1}" },

                price = item.getValue(
                    "price", "cost"
                ).ifEmpty { "Liên hệ" },

                image = item.getValue(
                    "image", "imageUrl", "thumbnail", "url", "imgURL", "img", "imageURL"
                ),

                description = item.getValue(
                    "description", "desc", "detail", "des"
                ).ifEmpty { "Chưa có mô tả sản phẩm" }
            )
        }
    }

    private fun JSONObject.getValue(vararg keys: String): String {
        for (key in keys) {
            val value = opt(key)
            if (value != null && value != JSONObject.NULL) {
                return value.toString()
            }
        }
        return ""
    }
}

// MAIN ACTIVITY
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                ProductApp()
            }
        }
    }
}

// ỨNG DỤNG
@Composable
fun ProductApp() {

    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
    }

    var selectedProduct by remember {
        mutableStateOf<Product?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf("")
    }

    val scope = rememberCoroutineScope()

    // GỌI API GET
    fun loadProducts() {
        scope.launch {
            loading = true
            error = ""

            try {
                products = ApiService.getProducts()
            } catch (e: Exception) {
                error = e.message ?: "Không thể kết nối API"
            }

            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadProducts()
    }

    if (selectedProduct != null) {

        ProductDetail(
            product = selectedProduct!!,
            onBack = {
                selectedProduct = null
            }
        )

    } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {

            // HEADER
            Text(
                text = "Danh sách sản phẩm",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2196F3),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(20.dp)
            )

            when {
                loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error.isNotEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = error,
                            color = Color.Red
                        )

                        Button(onClick = { loadProducts() }) {
                            Text("Thử lại")
                        }
                    }
                }

                products.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Không có sản phẩm")
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(products) { product ->

                            ProductItem(
                                product = product,
                                onClick = {
                                    selectedProduct = product
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ITEM SẢN PHẨM
@Composable
fun ProductItem(
    product: Product,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color.White,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AsyncImage(
            model = product.image,
            contentDescription = product.name,
            modifier = Modifier.size(100.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Giá: ${product.price}",
                color = Color.Red,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Xem chi tiết",
                color = Color(0xFF2196F3),
                fontSize = 13.sp
            )
        }
    }
}

// CHI TIẾT SẢN PHẨM
@Composable
fun ProductDetail(
    product: Product,
    onBack: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {

        // THANH TIÊU ĐỀ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "❮",
                color = Color(0xFF2196F3),
                fontSize = 25.sp,
                modifier = Modifier.clickable {
                    onBack()
                }
            )

            Spacer(modifier = Modifier.width(25.dp))

            Text(
                text = "Product detail",
                color = Color(0xFF2196F3),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }

        // HÌNH ẢNH
        AsyncImage(
            model = product.image,
            contentDescription = product.name,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .padding(12.dp)
        )

        // TÊN SẢN PHẨM
        Text(
            text = product.name,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp
            )
        )

        // GIÁ
        Text(
            text = "Giá: ${product.price}",
            color = Color.Red,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(16.dp)
        )

        // MÔ TẢ
        Text(
            text = product.description,
            fontSize = 14.sp,
            color = Color.DarkGray,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(
                    Color(0xFFF2F2F2),
                    RoundedCornerShape(10.dp)
                )
                .padding(16.dp)
        )
    }
}

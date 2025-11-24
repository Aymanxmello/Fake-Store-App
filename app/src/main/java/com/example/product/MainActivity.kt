package com.example.product

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL
import java.text.DecimalFormat

// --- 1. Product Data Model ---
// Represents a single product from the API
data class Product(
    val id: Int,
    val title: String,
    val price: Double,
    val description: String,
    val category: String,
    val image: String,
    val rating: Rating
)

data class Rating(
    val rate: Double,
    val count: Int
)

// --- 2. RecyclerView Adapter ---
// Handles binding the Product data to the product_item.xml layout
class ProductAdapter(private val products: List<Product>) :
    RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    // Define the ViewHolder class
    class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.product_title)
        val price: TextView = view.findViewById(R.id.product_price)
        val image: ImageView = view.findViewById(R.id.product_image)
        val rating: TextView = view.findViewById(R.id.product_rating)
    }

    // Creates new ViewHolders for the items in the RecyclerView
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.product_item, parent, false)
        return ProductViewHolder(view)
    }

    // Replaces the content of a ViewHolder's view with data
    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        holder.title.text = product.title

        // Format price to two decimal places
        val formatter = DecimalFormat("$#,##0.00")
        holder.price.text = formatter.format(product.price)

        // Load image using Coil library (or Glide/Picasso)
        holder.image.load(product.image) {
            crossfade(true) // Use an error drawable
        }

        // Display rating information
        holder.rating.text = "${product.rating.rate} stars (${product.rating.count} reviews)"
    }

    // Returns the total number of items in the list
    override fun getItemCount() = products.size
}

// --- 3. Main Activity Logic ---
class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var loadingText: TextView
    private val API_URL = "https://fakestoreapi.com/products"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recycler_view_products)
        loadingText = findViewById(R.id.loading_text)
        recyclerView.layoutManager = LinearLayoutManager(this)

        fetchProducts()
    }

    private fun fetchProducts() {
        // Use lifecycleScope for coroutine management, ensures cancellation on lifecycle events
        lifecycleScope.launch {
            try {
                // Show loading indicator
                loadingText.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE

                // Perform network request on IO dispatcher (background thread)
                val jsonString = withContext(Dispatchers.IO) {
                    URL(API_URL).readText()
                }

                // Parse JSON array and convert to list of Product objects
                val products = parseProducts(jsonString)

                // Update UI on the Main dispatcher (UI thread)
                withContext(Dispatchers.Main) {
                    loadingText.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    recyclerView.adapter = ProductAdapter(products)
                }
            } catch (e: Exception) {
                // Handle exceptions (network error, parsing error)
                Log.e("MainActivity", "Error fetching products: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    loadingText.text = "Failed to load products. Check internet connection."
                }
            }
        }
    }

    // Simple JSON parsing function (Replace with proper Gson/Serialization for production)
    private fun parseProducts(jsonString: String): List<Product> {
        val products = mutableListOf<Product>()
        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.getJSONObject(i)

            val ratingObject = jsonObject.getJSONObject("rating")
            val rating = Rating(
                rate = ratingObject.getDouble("rate"),
                count = ratingObject.getInt("count")
            )

            val product = Product(
                id = jsonObject.getInt("id"),
                title = jsonObject.getString("title"),
                price = jsonObject.getDouble("price"),
                description = jsonObject.getString("description"),
                category = jsonObject.getString("category"),
                image = jsonObject.getString("image"),
                rating = rating
            )
            products.add(product)
        }
        return products
    }
}
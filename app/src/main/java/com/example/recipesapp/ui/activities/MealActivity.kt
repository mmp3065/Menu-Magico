package com.example.recipesapp.activities

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.recipesapp.R
import com.example.recipesapp.adapters.IngredientsAdapter
import com.example.recipesapp.databinding.ActivityMealBinding
import com.example.recipesapp.db.MealDatabase
import com.example.app.DatabaseHelper
import com.example.recipesapp.data.db.entity.Comment
import com.example.recipesapp.data.db.entity.Meal
import com.example.recipesapp.fragments.HomeFragment
import com.example.recipesapp.ui.adapters.CommentsAdapter
import com.example.recipesapp.viewModel.MealViewModel
import com.example.recipesapp.viewModel.MealViewModelFactory

class MealActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMealBinding
    private lateinit var mealMvvm: MealViewModel
    private lateinit var ingredientsAdapter: IngredientsAdapter
    private lateinit var commentsAdapter: CommentsAdapter

    private lateinit var mealId: String
    private lateinit var mealName: String
    private lateinit var mealThumb: String
    private lateinit var youtubeLink: String

    private var mealToSave: Meal? = null
    private var currentUsername: String? = null  // Usuario logueado

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMealBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val mealDatabase = MealDatabase.getInstance(this)
        val viewModelFactory = MealViewModelFactory(mealDatabase)
        mealMvvm = ViewModelProvider(this, viewModelFactory)[MealViewModel::class.java]

        currentUsername = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE).getString("username", null)

        getInformationFromIntent()
        setInformationInViews()
        loadingCase()
        mealMvvm.getMealDetail(mealId)
        observerMealDetailsLiveData()

        onYoutubeImageClick()
        onFavoriteButtonClick()
        setupCommentsSection()
        loadComments()
    }

    private fun getInformationFromIntent() {
        intent?.let {
            mealId = it.getStringExtra(HomeFragment.MEAL_ID) ?: ""
            mealName = it.getStringExtra(HomeFragment.MEAL_NAME) ?: ""
            mealThumb = it.getStringExtra(HomeFragment.MEAL_THUMB) ?: ""
        }
    }

    private fun setInformationInViews() {
        Glide.with(this)
            .load(mealThumb)
            .into(binding.imgMealDetail)

        binding.collapsingToolbar.title = mealName
        binding.collapsingToolbar.setCollapsedTitleTextColor(
            ContextCompat.getColor(this, R.color.white)
        )
        binding.collapsingToolbar.setExpandedTitleColor(
            ContextCompat.getColor(this, R.color.white)
        )
    }

    private fun loadingCase() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnAddFav.visibility = View.INVISIBLE
        binding.tvInstructionsTitle.visibility = View.INVISIBLE
        binding.tvCategory.visibility = View.INVISIBLE
        binding.tvArea.visibility = View.INVISIBLE
        binding.imgYoutube.visibility = View.INVISIBLE
    }

    private fun onResponseCase() {
        binding.progressBar.visibility = View.INVISIBLE
        binding.btnAddFav.visibility = View.VISIBLE
        binding.tvInstructionsTitle.visibility = View.VISIBLE
        binding.tvCategory.visibility = View.VISIBLE
        binding.tvArea.visibility = View.VISIBLE
        binding.imgYoutube.visibility = View.VISIBLE
    }

    @SuppressLint("SetTextI18n")
    private fun observerMealDetailsLiveData() {
        mealMvvm.observerMealDetailsLiveData().observe(this) { meal ->
            onResponseCase()
            mealToSave = meal

            binding.tvArea.text = "Area: ${meal?.strArea ?: "N/A"}"
            binding.tvCategory.text = "Category: ${meal?.strCategory ?: "N/A"}"
            binding.tvInstructions.text = meal?.strInstructions ?: ""
            youtubeLink = meal?.strYoutube ?: ""

            val ingredients = meal?.let { getIngredientsList(it) } ?: emptyList()
            ingredientsAdapter = IngredientsAdapter(ingredients)
            binding.rvIngredients.layoutManager = GridLayoutManager(this, 3)
            binding.rvIngredients.adapter = ingredientsAdapter
        }
    }

    private fun onYoutubeImageClick() {
        binding.imgYoutube.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, youtubeLink.toUri())
            startActivity(intent)
        }
    }

    private fun onFavoriteButtonClick() {
        binding.btnAddFav.setOnClickListener {
            mealToSave?.let {
                mealMvvm.insertMeal(it)
                Toast.makeText(this, "Saved recipe", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getIngredientsList(meal: Meal): List<IngredientsAdapter.Ingredient> {
        val list = mutableListOf<IngredientsAdapter.Ingredient>()
        val cls = meal::class.java

        for (i in 1..20) {
            val ingredientField = cls.getDeclaredField("strIngredient$i")
            val measureField = cls.getDeclaredField("strMeasure$i")

            ingredientField.isAccessible = true
            measureField.isAccessible = true

            val ingredient = ingredientField.get(meal) as? String
            val measure = measureField.get(meal) as? String

            if (!ingredient.isNullOrBlank() && !ingredient.equals("null", true)) {
                list.add(
                    IngredientsAdapter.Ingredient(
                        name = ingredient.trim(),
                        measure = measure?.trim() ?: ""
                    )
                )
            }
        }

        return list
    }

    // --- NUEVAS FUNCIONES PARA COMENTARIOS ---

    private fun setupCommentsSection() {
        commentsAdapter = CommentsAdapter()
        binding.rvComments.layoutManager = LinearLayoutManager(this)
        binding.rvComments.adapter = commentsAdapter

        binding.btnSendComment.setOnClickListener {
            val commentText = binding.etComment.text.toString().trim()
            if (commentText.isNotEmpty() && currentUsername != null) {
                val dbHelper = DatabaseHelper(this)
                dbHelper.addComment(mealId, currentUsername!!, commentText)
                binding.etComment.text.clear()
                Toast.makeText(this, "Comment added", Toast.LENGTH_SHORT).show()
                loadComments()
            } else {
                Toast.makeText(this, "Please enter a comment", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadComments() {
        val dbHelper = DatabaseHelper(this)
        val comments: List<Comment> = dbHelper.getCommentsForRecipe(mealId)
        commentsAdapter.submitList(comments)
    }
}

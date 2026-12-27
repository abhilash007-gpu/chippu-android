package app.chippu.timer.ui

import androidx.annotation.DrawableRes
import app.chippu.timer.R

data class BuddyItem(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int? = null
)

object BuddyCatalog {
    val all: List<BuddyItem> = listOf(
        BuddyItem("avocado", "Avocado", null),
        BuddyItem("bee", "Bee", R.drawable.buddy_bee),
        BuddyItem("burger", "Burger", R.drawable.buddy_burger),
        BuddyItem("cactus", "Cactus", R.drawable.buddy_cactus),
        BuddyItem("calico_cat", "Calico Cat", R.drawable.buddy_calico_cat),
        BuddyItem("carrot", "Carrot", R.drawable.buddy_carrot),
        BuddyItem("chick", "Chick", R.drawable.buddy_chick),
        BuddyItem("cow", "Cow", R.drawable.buddy_cow),
        BuddyItem("cupcake", "Cupcake", R.drawable.buddy_cupcake),
        BuddyItem("dino_egg", "Dino Egg", R.drawable.buddy_dino_egg),
        BuddyItem("flame", "Flame", R.drawable.buddy_flame),
        BuddyItem("frog", "Frog", R.drawable.buddy_frog),
        BuddyItem("ghost", "Ghost", R.drawable.buddy_ghost),
        BuddyItem("hamster", "Hamster", R.drawable.buddy_hamster),
        BuddyItem("koala", "Koala", R.drawable.buddy_koala),
        BuddyItem("lamb", "Lamb", R.drawable.buddy_lamb),
        BuddyItem("octopus", "Octopus", R.drawable.buddy_octopus),
        BuddyItem("owl", "Owl", R.drawable.buddy_owl),
        BuddyItem("panda", "Panda", R.drawable.buddy_panda),
        BuddyItem("shiba", "Shiba", R.drawable.buddy_shiba),
        BuddyItem("sprout", "Sprout", R.drawable.buddy_sprout),
        BuddyItem("strawberry", "Strawberry", R.drawable.buddy_strawberry)
    )

    fun byId(id: String): BuddyItem = all.firstOrNull { it.id == id } ?: all.first()
}

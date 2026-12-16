package com.example.concertx.util
import android.widget.ImageView
import com.bumptech.glide.Glide

object imageLoader {
    fun load(view: ImageView, source: String) {
        val ctx = view.context
        val target: Any = if (source.startsWith("http")) {
            source
        } else {
            val resId = ctx.resources.getIdentifier(
                source.substringBeforeLast("."), "drawable", ctx.packageName
            )
            if (resId != 0) resId else android.R.drawable.ic_menu_gallery
        }
        Glide.with(view)
            .load(target)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_gallery)
            .into(view)
    }
}
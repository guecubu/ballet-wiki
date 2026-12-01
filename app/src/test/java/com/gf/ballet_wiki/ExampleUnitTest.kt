package com.gf.ballet_wiki

import com.gf.ballet_wiki.data.remote.api.RetrofitClient
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File

class ExampleUnitTest {
    @Test
    fun testBalletApiCovers() = runBlocking {
        try {
            val list = RetrofitClient.balletApiService.getBallets()
            val sb = StringBuilder()
            sb.append("Total Ballets: ${list.size}\n")
            list.forEachIndexed { idx, ballet ->
                val coverUrl = ballet.multimedia?.coverImageUrl
                val ratio = ballet.multimedia?.coverAspectRatio
                sb.append("[$idx] ID=${ballet.id}, Title=${ballet.title}\n")
                sb.append("      coverUrl=$coverUrl\n")
                sb.append("      ratio=$ratio\n")
            }
            File("ballet_api_covers.txt").writeText(sb.toString())
            println("Wrote ballet API covers to ballet_api_covers.txt")
        }
        catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
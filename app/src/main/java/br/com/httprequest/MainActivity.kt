package br.com.httprequest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.graphics.BitmapFactory

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Obtém o RecyclerView definido no layout principal
        val recycler = findViewById<RecyclerView>(R.id.recyclerChampions)

        // Define o layout do RecyclerView como uma lista vertical
        recycler.layoutManager = LinearLayoutManager(this)

        // Cria uma nova thread para executar a requisição HTTP (não pode ser feita na thread principal)
        thread {
            // URL do endpoint que retorna a lista de campeões
            val url = URL("http://girardon.com.br:3001/champions")

            // Abre a conexão HTTP
            val conn = url.openConnection() as HttpURLConnection

            // Lê o conteúdo da resposta (JSON) como texto
            val data = conn.inputStream.bufferedReader().readText()

            // Converte o texto JSON em um array JSON
            val json = JSONArray(data)

            // Cria uma lista mutável para armazenar os campeões convertidos
            val champions = mutableListOf<Champion>()

            // Percorre todos os objetos do JSON e transforma em instâncias da classe Champion
            for (i in 0 until json.length()) {
                val obj = json.getJSONObject(i)
                champions.add(
                    Champion(
                        obj.getString("name"),
                        obj.getString("title"),
                        obj.getJSONArray("tags").join(", ").replace("\"", ""),
                        obj.getString("icon")
                    )
                )
            }

            // Atualiza a interface (RecyclerView) na thread principal
            runOnUiThread {
                recycler.adapter = ChampionAdapter(champions)
            }
        }
    }
}

// Classe de dados que representa um campeão
data class Champion(val name: String, val title: String, val tags: String, val icon: String)

// Adapter do RecyclerView — responsável por criar e preencher os cards com os dados dos campeões
class ChampionAdapter(private val list: List<Champion>) :
    RecyclerView.Adapter<ChampionAdapter.ViewHolder>() {

    // ViewHolder armazena as referências dos elementos visuais de cada item
    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgChampion)
        val name: TextView = v.findViewById(R.id.tvName)
        val title: TextView = v.findViewById(R.id.tvTitle)
        val tags: TextView = v.findViewById(R.id.tvTags)
    }

    // Cria o layout de cada item da lista (inflando o XML do card)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_champion, parent, false)
        return ViewHolder(v)
    }

    // Preenche os dados do campeão em cada item da lista
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val c = list[position]
        holder.name.text = c.name
        holder.title.text = c.title
        holder.tags.text = c.tags

        // Faz o download da imagem do campeão em uma thread separada
        thread {
            try {
                val url = URL(c.icon)
                val bmp = BitmapFactory.decodeStream(url.openConnection().getInputStream())
                // Atualiza a imagem no ImageView na thread principal
                holder.itemView.post { holder.img.setImageBitmap(bmp) }
            } catch (_: Exception) { }
        }
    }

    // Retorna o número total de itens da lista
    override fun getItemCount() = list.size
}

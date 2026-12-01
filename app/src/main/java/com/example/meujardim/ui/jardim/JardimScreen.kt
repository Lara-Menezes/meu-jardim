package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.meujardim.R
import com.example.meujardim.ui.identificacao.CabecalhoPagina
import com.example.meujardim.ui.identificacao.PaginaIdentificacao

@Composable
internal fun JardimScreen() = PaginaIdentificacao {
    CabecalhoPagina("Seu jardim")
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_folha),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text("Seu jardim está a caminho", style = MaterialTheme.typography.titleLarge)
            Text("Em breve, você poderá organizar suas plantas e reunir as fotos delas aqui.")
        }
    }
}

package com.gf.ballet_wiki.screens

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gf.ballet_wiki.data.repository.BalletRepository
import com.gf.ballet_wiki.screens.catalog.CatalogViewModel
import com.gf.ballet_wiki.screens.detail.DetailViewModel
import com.gf.ballet_wiki.screens.notes.NotesViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            CatalogViewModel(
                    repository = balletRepository()
                            )
        }
        initializer {
            DetailViewModel(
                    repository = balletRepository()
                           )
        }
        initializer {
            NotesViewModel(
                    repository = balletRepository()
                          )
        }
    }
}

fun CreationExtras.balletRepository(): BalletRepository {
    val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
    return BalletRepository.getInstance(application)
}

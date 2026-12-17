package com.movieshelf.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.movieshelf.app.MovieShelfApplication
import com.movieshelf.app.ui.AppViewModelFactory
import com.movieshelf.app.ui.auth.AuthViewModel
import com.movieshelf.app.ui.auth.LoginScreen
import com.movieshelf.app.ui.detail.DetailScreen
import com.movieshelf.app.ui.detail.DetailViewModel
import com.movieshelf.app.ui.edit.EditScreen
import com.movieshelf.app.ui.edit.EditViewModel
import com.movieshelf.app.ui.search.SearchScreen
import com.movieshelf.app.ui.search.SearchViewModel
import com.movieshelf.app.ui.shaker.ShakerScreen
import com.movieshelf.app.ui.shaker.ShakerViewModel
import com.movieshelf.app.ui.shelf.ShelfScreen
import com.movieshelf.app.ui.shelf.ShelfViewModel

/**
 * Host nawigacji + bramka Firebase Auth.
 * Nawigacja w [NavViewModel] — nie ginie przy obrocie emulatora.
 */
@Composable
fun MovieShelfApp(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as MovieShelfApplication
    val authFactory = remember { AppViewModelFactory(app) }
    val authViewModel: AuthViewModel = viewModel(factory = authFactory)
    val navViewModel: NavViewModel = viewModel()
    // Gdy te wartości się zmienią, Compose sam odświeży widok
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()
    val route by navViewModel.route.collectAsState()

    // Bez zalogowania (lub trybu gościa) widać tylko ekran logowania
    if (!isLoggedIn) {
        LoginScreen(viewModel = authViewModel, modifier = modifier)
        return
    }

    // Klucz z id konta: po zmianie konta powstają nowe ViewModele, bez danych poprzedniego
    val ownerId = authViewModel.ownerId

    // Wybór ekranu na podstawie aktualnej trasy
    when (val current = route) {
        AppRoute.Login -> LoginScreen(viewModel = authViewModel, modifier = modifier)

        AppRoute.Shelf -> {
            val shelfVm: ShelfViewModel = viewModel(key = "shelf-$ownerId", factory = authFactory)
            ShelfScreen(
                viewModel = shelfVm,
                userEmail = authViewModel.userEmail,
                onOpenDetail = { id -> navViewModel.navigate(AppRoute.Detail(id)) },
                onOpenSearch = { navViewModel.goHome(AppRoute.Search) },
                onOpenShaker = { navViewModel.goHome(AppRoute.Shaker) },
                onSignOut = {
                    authViewModel.signOut()
                    navViewModel.goHome(AppRoute.Shelf)
                },
                modifier = modifier
            )
        }

        AppRoute.Shaker -> {
            val shakerVm: ShakerViewModel = viewModel(key = "shaker-$ownerId", factory = authFactory)
            ShakerScreen(
                viewModel = shakerVm,
                onBack = { navViewModel.goHome(AppRoute.Shelf) },
                onOpenShelf = { navViewModel.goHome(AppRoute.Shelf) },
                onOpenSearch = { navViewModel.goHome(AppRoute.Search) },
                onOpenDetail = { id -> navViewModel.openDetail(id) },
                modifier = modifier
            )
        }

        AppRoute.Search -> {
            val searchVm: SearchViewModel = viewModel(key = "search-$ownerId", factory = authFactory)
            SearchScreen(
                viewModel = searchVm,
                onCancel = { navViewModel.goHome(AppRoute.Shelf) },
                onMovieAdded = { id -> navViewModel.openDetail(id) },
                modifier = modifier
            )
        }

        is AppRoute.Detail -> {
            // Osobny ViewModel dla każdego filmu (klucz zawiera id)
            val detailFactory = remember(current.movieId) {
                AppViewModelFactory(app, current.movieId)
            }
            val detailVm: DetailViewModel = viewModel(
                key = "detail-${current.movieId}",
                factory = detailFactory
            )
            DetailScreen(
                viewModel = detailVm,
                onBack = { navViewModel.goBack() },
                onEdit = { id -> navViewModel.navigate(AppRoute.Edit(id)) },
                modifier = modifier
            )
        }

        is AppRoute.Edit -> {
            val editFactory = remember(current.movieId) {
                AppViewModelFactory(app, current.movieId)
            }
            val editVm: EditViewModel = viewModel(
                key = "edit-${current.movieId}",
                factory = editFactory
            )
            EditScreen(
                viewModel = editVm,
                onCancel = { navViewModel.goBack() },
                onSaved = { navViewModel.goBack() },
                onDeleted = { navViewModel.goHome(AppRoute.Shelf) },
                modifier = modifier
            )
        }
    }
}

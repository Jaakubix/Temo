package com.movieshelf.app.ui.navigation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Stan nawigacji w ViewModelu — przeżywa obrót ekranu / rekreację Activity.
 * (Na emulatorze Virtual sensors → Rotate wcześniej kasowało remember{} i wracało na Półkę.)
 */
class NavViewModel : ViewModel() {

    /** Ekran, który widać teraz. Na początku półka */
    private val _route = MutableStateFlow<AppRoute>(AppRoute.Shelf)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    /** Poprzednie ekrany, potrzebne do przycisku „Wróć” */
    private val _backStack = MutableStateFlow<List<AppRoute>>(emptyList())
    val backStack: StateFlow<List<AppRoute>> = _backStack.asStateFlow()

    /** Otwiera nowy ekran i zapamiętuje obecny */
    fun navigate(target: AppRoute) {
        _backStack.update { it + _route.value }
        _route.value = target
    }

    /** Wraca do poprzedniego ekranu, a gdy go nie ma, to na półkę */
    fun goBack() {
        val stack = _backStack.value
        val previous = stack.lastOrNull()
        if (previous != null) {
            _backStack.value = stack.dropLast(1)
            _route.value = previous
        } else {
            _route.value = AppRoute.Shelf
        }
    }

    /** Otwiera ekran i czyści historię (np. kliknięcie w dolnym pasku) */
    fun goHome(target: AppRoute) {
        _backStack.value = emptyList()
        _route.value = target
    }

    /** Otwiera szczegóły filmu tuż po dodaniu. „Wróć” prowadzi wtedy na półkę */
    fun openDetail(id: Long) {
        _backStack.value = emptyList()
        _route.value = AppRoute.Detail(id)
    }
}

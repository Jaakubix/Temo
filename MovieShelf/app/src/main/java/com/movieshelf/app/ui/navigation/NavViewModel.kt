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

    private val _route = MutableStateFlow<AppRoute>(AppRoute.Shelf)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppRoute>>(emptyList())
    val backStack: StateFlow<List<AppRoute>> = _backStack.asStateFlow()

    fun navigate(target: AppRoute) {
        _backStack.update { it + _route.value }
        _route.value = target
    }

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

    fun goHome(target: AppRoute) {
        _backStack.value = emptyList()
        _route.value = target
    }

    fun openDetail(id: Long) {
        _backStack.value = emptyList()
        _route.value = AppRoute.Detail(id)
    }
}

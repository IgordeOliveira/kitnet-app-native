package com.igoroliveiradev.consumo.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.igoroliveiradev.consumo.ConsumoApplication
import com.igoroliveiradev.consumo.data.EntriesRepository
import com.igoroliveiradev.consumo.data.SettingsRepository
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.domain.period.Period
import com.igoroliveiradev.consumo.domain.period.currentPeriod
import com.igoroliveiradev.consumo.share.MonthShare
import com.igoroliveiradev.consumo.ui.editmonth.EditMonthScreen
import com.igoroliveiradev.consumo.ui.editmonth.EditMonthViewModel
import com.igoroliveiradev.consumo.ui.entry.EntryFormViewModel
import com.igoroliveiradev.consumo.ui.history.HistoryScreen
import com.igoroliveiradev.consumo.ui.history.HistoryViewModel
import com.igoroliveiradev.consumo.ui.home.HomeScreen
import com.igoroliveiradev.consumo.ui.home.HomeViewModel

/** Rotas do app (design, decisão 3). O mês das rotas é 0..11, como no domínio. */
object AppRoutes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val ARG_YEAR = "year"
    const val ARG_MONTH = "month"
    const val EDIT_MONTH = "editMonth/{$ARG_YEAR}/{$ARG_MONTH}"

    /** Rota concreta de "Editar mês"; [month] é 0..11. */
    fun editMonth(month: Int, year: Int): String = "editMonth/$year/$month"
}

/** O que as telas precisam de fora; em produção vem do `AppContainer`, nos testes são fakes. */
class AppDependencies(
    val entriesRepository: EntriesRepository,
    val settingsRepository: SettingsRepository,
    val today: () -> Period = { currentPeriod() },
    val shareMonth: ShareMonthFunction = MonthShare::share,
)

@Composable
fun rememberAppDependencies(): AppDependencies {
    val app = LocalContext.current.applicationContext as ConsumoApplication
    return remember(app) {
        AppDependencies(app.container.entriesRepository, app.container.settingsRepository)
    }
}

/**
 * Navegação entre Início, Histórico e Editar mês (porta do `Stack` de `app/_layout.tsx`).
 * "Compartilhar" nas duas listas chama `MonthShare.share`; uma falha abre o diálogo "Compartilhar".
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    dependencies: AppDependencies = rememberAppDependencies(),
) {
    val shareController = rememberMonthShareController(dependencies.shareMonth)
    val entryFormFactory = remember(dependencies) {
        { type: UtilityType, month: Int, year: Int, entry: Entry? ->
            EntryFormViewModel.factory(
                dependencies.entriesRepository,
                dependencies.settingsRepository,
                type,
                month,
                year,
                entry,
            )
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.HOME,
        modifier = modifier.fillMaxSize(),
    ) {
        composable(AppRoutes.HOME) { entry ->
            HomeScreen(
                viewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HomeViewModel(dependencies.entriesRepository, dependencies.today) }
                    },
                ),
                onOpenMonth = { month, year -> navController.navigateFrom(entry, AppRoutes.editMonth(month, year)) },
                onOpenHistory = dropUnlessResumed { navController.navigate(AppRoutes.HISTORY) },
                onShareMonth = shareController::share,
                entryFormFactory = { type, month, year -> entryFormFactory(type, month, year, null) },
            )
        }

        composable(AppRoutes.HISTORY) { entry ->
            HistoryScreen(
                onOpenMonth = { month, year -> navController.navigateFrom(entry, AppRoutes.editMonth(month, year)) },
                onShareMonth = shareController::share,
                viewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HistoryViewModel(dependencies.entriesRepository, dependencies.today) }
                    },
                ),
            )
        }

        composable(
            AppRoutes.EDIT_MONTH,
            arguments = listOf(
                navArgument(AppRoutes.ARG_YEAR) { type = NavType.IntType },
                navArgument(AppRoutes.ARG_MONTH) { type = NavType.IntType },
            ),
        ) { entry ->
            val year = entry.arguments?.getInt(AppRoutes.ARG_YEAR) ?: -1
            val month = entry.arguments?.getInt(AppRoutes.ARG_MONTH) ?: -1
            EditMonthScreen(
                viewModel = viewModel(
                    factory = EditMonthViewModel.factory(dependencies.entriesRepository, month, year),
                ),
                onBack = dropUnlessResumed { navController.popBackStack() },
                entryFormFactory = entryFormFactory,
            )
        }
    }

    ShareErrorDialog(shareController)
}

/** Navega só se o destino de origem está ativo: evita empilhar a mesma tela com toques duplos. */
private fun NavHostController.navigateFrom(from: NavBackStackEntry, route: String) {
    if (from.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) navigate(route)
}

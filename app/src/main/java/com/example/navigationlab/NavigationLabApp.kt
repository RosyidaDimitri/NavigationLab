package com.example.navigationlab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.navigationlab.data.local.DatabaseProvider
import com.example.navigationlab.data.preferences.UserPreferencesRepository
import com.example.navigationlab.data.remote.RetrofitClient
import com.example.navigationlab.data.remote.StudentRemoteDataSource
import com.example.navigationlab.data.repository.DefaultStudentRepository
import com.example.navigationlab.data.repository.FavoriteRepository
import com.example.navigationlab.ui.detail.DetailViewModel
import com.example.navigationlab.ui.favorites.FavoritesViewModel
import com.example.navigationlab.ui.home.HomeViewModel
import com.example.navigationlab.ui.screen.AboutScreen
import com.example.navigationlab.ui.screen.DetailScreen
import com.example.navigationlab.ui.screen.FavoritesScreen
import com.example.navigationlab.ui.screen.HomeScreen
import com.example.navigationlab.ui.screen.ProfileScreen
import com.google.android.gms.location.LocationServices
import com.example.navigationlab.data.location.DefaultLocationRepository
import com.example.navigationlab.ui.location.LocationViewModel
import com.example.navigationlab.ui.location.LocationScreen

@Composable
fun NavigationLabApp() {

    val repository = remember {
        DefaultStudentRepository(
            StudentRemoteDataSource(RetrofitClient.instance)
        )
    }

    val context = LocalContext.current

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val locationRepository = remember {
        DefaultLocationRepository(
            context.applicationContext,
            fusedLocationClient
        )
    }

    val preferencesRepository = remember {
        UserPreferencesRepository(context.applicationContext)
    }

    val favoriteRepository = remember {
        FavoriteRepository(
            DatabaseProvider.getDatabase(context)
                .favoriteStudentDao()
        )
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {

        // HOME
        composable(Routes.HOME) {

            val homeViewModel: HomeViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        HomeViewModel(
                            repository,
                            preferencesRepository
                        )
                    }
                }
            )

            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val searchQuery by homeViewModel.searchQuery.collectAsStateWithLifecycle()

            HomeScreen(
                uiState = homeUiState,
                searchQuery = searchQuery,
                onSearchQueryChange = homeViewModel::onSearchQueryChange,
                onOpenDetail = { id ->
                    navController.navigate(Routes.detail(id))
                },
                onOpenProfile = {
                    navController.navigate(Routes.PROFILE)
                },
                onOpenAbout = {
                    navController.navigate(Routes.ABOUT)
                },
                onOpenFavorites = {
                    navController.navigate(Routes.FAVORITES)
                },
                onOpenLocation = {
                    navController.navigate(Routes.LOCATION)
                },
                onRetry = homeViewModel::retry,
                onRefresh = homeViewModel::refresh
            )
        }

        // DETAIL
        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("studentId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->

            val id = backStackEntry.arguments?.getInt("studentId")
                ?: return@composable

            val detailViewModel: DetailViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        DetailViewModel(
                            repository,
                            favoriteRepository
                        )
                    }
                }
            )

            val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(id) {
                detailViewModel.loadStudent(id)
            }

            DetailScreen(
                uiState = detailUiState,
                onBack = {
                    navController.popBackStack()
                },
                onRetry = {
                    detailViewModel.loadStudent(id)
                },
                onToggleFavorite = {
                    detailViewModel.toggleFavorite()
                }
            )
        }

        // FAVORITES
        composable(Routes.FAVORITES) {

            val favoritesViewModel: FavoritesViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        FavoritesViewModel(
                            favoriteRepository,
                            preferencesRepository
                        )
                    }
                }
            )

            val favoritesUiState by favoritesViewModel.uiState.collectAsStateWithLifecycle()

            FavoritesScreen(
                uiState = favoritesUiState,
                onBack = {
                    navController.popBackStack()
                },
                onOpenDetail = { id ->
                    navController.navigate(Routes.detail(id))
                },
                onSortChange = favoritesViewModel::setSortAscending
            )
        }

        // PROFILE
        composable(route = Routes.PROFILE) {
            ProfileScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // ABOUT
        composable(route = Routes.ABOUT) {
            AboutScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // LOCATION
        composable(route = Routes.LOCATION) {

            val locationViewModel: LocationViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        LocationViewModel(locationRepository)
                    }
                }
            )

            LocationScreen(
                viewModel = locationViewModel
            )
        }
    }
}
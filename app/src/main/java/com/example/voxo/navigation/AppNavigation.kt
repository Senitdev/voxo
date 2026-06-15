package com.example.voxo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.voxo.screen.MainContactListScreen
import com.example.voxo.viewmodel.TalkieViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.voxo.repository.ContactRepository
import com.example.voxo.screen.RegisterScreen
import com.example.voxo.screen.TalkieWalkieScreen
import com.example.voxo.session.UserManagement
import com.example.voxo.viewmodel.ContactViewModel

// Définition des routes de l'application
sealed class Screen(theRoute: String) {
    val route = theRoute
    object ContactList : Screen("contact_list")
    object TalkieWalkie : Screen("talkie_walkie/{contactName},{contactPhone}") {
        fun createRoute(contactName: String,contactphone:String) = "talkie_walkie/$contactName,$contactphone"
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val userManager = remember { UserManagement(context) }
    val navController = rememberNavController()
    val talkieViewModel:TalkieViewModel=viewModel()
    val repository= ContactRepository()
    // 2. Initialise le ViewModel en lui passant le repository
    val contactViewModel: ContactViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ContactViewModel(repository) as T
            }
        }
    )
    NavHost(
        navController = navController,
        startDestination = Screen.ContactList.route
    ) {
        // Écran 1 : Liste des contacts
        composable(route = Screen.ContactList.route) {
             if (userManager.getPhone()==null){
                 RegisterScreen(
                   onNavigateClick ={navController.navigate(Screen.ContactList.route)}
                 )
             }else {
                 MainContactListScreen(
                     viewModel = talkieViewModel,
                     contactViewModel = contactViewModel,
                     onContactClick = { name, phone ->
                         // Navigation vers l'écran Talkie en passant le nom en paramètre
                         navController.navigate(Screen.TalkieWalkie.createRoute(name, phone))
                     }
                 )
             }
        }

        // Écran 2 : Talkie-Walkie avec argument dynamique
        composable(
            route = Screen.TalkieWalkie.route,
            arguments = listOf(navArgument("contactName") { type = NavType.StringType })
        ) { backStackEntry ->
            // Récupération du paramètre passé dans l'URL de navigation
            val contactName = backStackEntry.arguments?.getString("contactName") ?: "Inconnu"
            val contactPhone=backStackEntry.arguments?.getString("contactPhone") ?: "Inconnu"
            TalkieWalkieScreen(
                contactName = contactName,
                contactphone =contactPhone ,
                onBackClick = {
                    // Retour en arrière sur la pile de navigation
                    navController.popBackStack()
                }
            )
        }
    }
}

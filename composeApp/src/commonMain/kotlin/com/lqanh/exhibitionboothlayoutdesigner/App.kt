package com.lqanh.exhibitionboothlayoutdesigner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorDialog
import com.lqanh.exhibitionboothlayoutdesigner.ui.AppTheme
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothListScreen
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothSetupScreen
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothUiState
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothViewModel
import com.lqanh.exhibitionboothlayoutdesigner.ui.CatalogScreen
import com.lqanh.exhibitionboothlayoutdesigner.ui.ChecklistScreen
import com.lqanh.exhibitionboothlayoutdesigner.ui.editor.EditorScreen
import com.lqanh.exhibitionboothlayoutdesigner.ui.nowMillis
import com.lqanh.exhibitionboothlayoutdesigner.ui.NewBoothDefaults
import com.lqanh.exhibitionboothlayoutdesigner.ui.VersionsScreen
import kotlinx.coroutines.launch

/** Holds one BoothViewModel per booth so all screens of a booth share it. */
private class BoothVmOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

@Composable
fun App(repo: BoothRepository) {
    AppTheme {
        Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) {
            val nav = rememberNavController()
            // Prefer the platform owner (Android Activity survives rotation); fall back to our own store.
            val platformOwner = LocalViewModelStoreOwner.current
            val vmOwner = platformOwner ?: remember { BoothVmOwner() }
            fun go(route: String) = nav.navigate(route) { launchSingleTop = true }
            // Pop only from the screen that is on top, so a double tap can't pop twice.
            fun NavBackStackEntry.back() {
                if (lifecycle.currentState == Lifecycle.State.RESUMED) nav.popBackStack()
            }
            val scope = rememberCoroutineScope()
            var appError by remember { mutableStateOf<String?>(null) }
            appError?.let { ErrorDialog(it, onDismiss = { appError = null }) }

            @Composable
            fun boothVm(entry: NavBackStackEntry): BoothViewModel {
                val id = entry.arguments?.getLong("id") ?: 0L
                return viewModel(viewModelStoreOwner = vmOwner, key = "booth-$id") { BoothViewModel(repo, id) }
            }

            val idArg = listOf(navArgument("id") { type = NavType.LongType })

            NavHost(nav, startDestination = "booths") {
                composable("booths") {
                    BoothListScreen(repo, onOpen = { go("booth/$it/editor") }, onNew = { go("booth/0/setup") }, onError = { appError = it })
                }
                composable("booth/{id}/setup", arguments = idArg) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    if (id == 0L) {
                        BoothSetupScreen(NewBoothDefaults, isNew = true, onBack = { entry.back() }) { b ->
                            scope.launch {
                                try {
                                    val newId = repo.createBooth(b)
                                    nav.navigate("booth/$newId/editor") { popUpTo("booths") }
                                } catch (e: Exception) {
                                    appError = "Could not create the booth. ${e.message ?: ""}".trim()
                                    entry.back()
                                }
                            }
                        }
                    } else {
                        val vm = boothVm(entry)
                        WhenLoaded(vm) { s ->
                            BoothSetupScreen(s.booth!!, isNew = false, onBack = { entry.back() }) { b ->
                                vm.updateBooth(b); entry.back()
                            }
                        }
                    }
                }
                composable("booth/{id}/catalog", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        CatalogScreen(
                            types = s.types,
                            placedCount = s.items.groupingBy { it.typeId }.eachCount(),
                            onBack = { entry.back() },
                            onSave = vm::saveType,
                            onDelete = vm::deleteType,
                        )
                    }
                }
                composable("booth/{id}/checklist", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        ChecklistScreen(s.checklist, s.issues, onBack = { entry.back() }, onSetInstalled = vm::setInstalled)
                    }
                }
                composable("booth/{id}/versions", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        VersionsScreen(
                            s.versions, s.types,
                            onBack = { entry.back() },
                            onSave = { label -> vm.saveVersion(label, nowMillis()) },
                            onRestore = { id -> vm.restoreVersion(id); entry.back() },
                            currentBooth = s.booth, currentItems = s.items,
                        )
                    }
                }
                composable("booth/{id}/editor", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        EditorScreen(
                            s,
                            onBack = { entry.back() },
                            onOpen = { screen -> go("booth/${vm.boothId}/$screen") },
                            onAdd = vm::addItem,
                            onMove = vm::moveItem,
                            onRotate = vm::rotateItem,
                            onRemove = vm::removeItem,
                            onSaveVersion = { label -> vm.saveVersion(label, nowMillis()) },
                            onMoveInside = vm::moveInside,
                            canUndo = vm.canUndo.collectAsState().value,
                            canRedo = vm.canRedo.collectAsState().value,
                            onUndo = vm::undo,
                            onRedo = vm::redo,
                            onDuplicate = vm::duplicateItem,
                            onSetLocked = vm::setLocked,
                            onSetNote = vm::setNote,
                        )
                    }
                }
            }
        }
    }
}

/** Shows a spinner until the booth's data is loaded; pops back if the booth no longer exists. */
@Composable
private fun WhenLoaded(vm: BoothViewModel, content: @Composable (BoothUiState) -> Unit) {
    val s by vm.state.collectAsState()
    val error by vm.error.collectAsState()
    error?.let { ErrorDialog(it, onDismiss = vm::clearError) }
    when {
        !s.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        s.booth == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Booth not found") }
        else -> content(s)
    }
}

fun NavHostController.boothRoute(id: Long, screen: String) = navigate("booth/$id/$screen")

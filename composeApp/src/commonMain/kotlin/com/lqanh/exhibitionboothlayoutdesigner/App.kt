package com.lqanh.exhibitionboothlayoutdesigner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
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

private val AppColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    secondary = Color(0xFF00897B),
    error = Color(0xFFD32F2F),
)

/** Holds one BoothViewModel per booth so all screens of a booth share it. */
private class BoothVmOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

@Composable
fun App(repo: BoothRepository) {
    MaterialTheme(colorScheme = AppColors) {
        Surface(Modifier.fillMaxSize()) {
            val nav = rememberNavController()
            val vmOwner = remember { BoothVmOwner() }
            val scope = rememberCoroutineScope()

            @Composable
            fun boothVm(entry: NavBackStackEntry): BoothViewModel {
                val id = entry.arguments?.getLong("id") ?: 0L
                return viewModel(viewModelStoreOwner = vmOwner, key = "booth-$id") { BoothViewModel(repo, id) }
            }

            val idArg = listOf(navArgument("id") { type = NavType.LongType })

            NavHost(nav, startDestination = "booths") {
                composable("booths") {
                    BoothListScreen(repo, onOpen = { nav.navigate("booth/$it/editor") }, onNew = { nav.navigate("booth/0/setup") })
                }
                composable("booth/{id}/setup", arguments = idArg) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    if (id == 0L) {
                        BoothSetupScreen(NewBoothDefaults, isNew = true, onBack = { nav.popBackStack() }) { b ->
                            scope.launch {
                                val newId = repo.createBooth(b)
                                nav.navigate("booth/$newId/editor") { popUpTo("booths") }
                            }
                        }
                    } else {
                        val vm = boothVm(entry)
                        WhenLoaded(vm) { s ->
                            BoothSetupScreen(s.booth!!, isNew = false, onBack = { nav.popBackStack() }) { b ->
                                vm.updateBooth(b); nav.popBackStack()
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
                            onBack = { nav.popBackStack() },
                            onSave = vm::saveType,
                            onDelete = vm::deleteType,
                        )
                    }
                }
                composable("booth/{id}/checklist", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        ChecklistScreen(s.checklist, s.issues, onBack = { nav.popBackStack() }, onSetInstalled = vm::setInstalled)
                    }
                }
                composable("booth/{id}/versions", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        VersionsScreen(
                            s.versions, s.types,
                            onBack = { nav.popBackStack() },
                            onSave = { label -> vm.saveVersion(label, nowMillis()) },
                            onRestore = { id -> vm.restoreVersion(id); nav.popBackStack() },
                        )
                    }
                }
                composable("booth/{id}/editor", arguments = idArg) { entry ->
                    val vm = boothVm(entry)
                    WhenLoaded(vm) { s ->
                        EditorScreen(
                            s,
                            onBack = { nav.popBackStack() },
                            onOpen = { screen -> nav.navigate("booth/${vm.boothId}/$screen") },
                            onAdd = vm::addItem,
                            onMove = vm::moveItem,
                            onRotate = vm::rotateItem,
                            onRemove = vm::removeItem,
                            onSaveVersion = { label -> vm.saveVersion(label, nowMillis()) },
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
    when {
        !s.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        s.booth == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Không tìm thấy gian hàng") }
        else -> content(s)
    }
}

fun NavHostController.boothRoute(id: Long, screen: String) = navigate("booth/$id/$screen")

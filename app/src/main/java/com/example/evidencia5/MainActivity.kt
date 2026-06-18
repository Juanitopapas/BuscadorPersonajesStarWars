package com.example.evidencia5

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class StarWarsResponse(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<StarWarsCharacter>
)

data class StarWarsCharacter(
    val name: String,
    val height: String,
    val mass: String,

    @SerializedName("hair_color")
    val hairColor: String,

    @SerializedName("skin_color")
    val skinColor: String,

    @SerializedName("eye_color")
    val eyeColor: String,

    @SerializedName("birth_year")
    val birthYear: String,

    val gender: String,
    val url: String
)

interface StarWarsApi {
    @GET("people/")
    suspend fun getCharacters(): StarWarsResponse
}

object RetrofitClient {

    private const val BASE_URL = "https://swapi.py4e.com/api/"

    val api: StarWarsApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StarWarsApi::class.java)
    }
}

class StarWarsRepository(
    private val api: StarWarsApi = RetrofitClient.api
) {
    suspend fun getCharacters(): List<StarWarsCharacter> {
        return api.getCharacters().results
    }
}

sealed interface StarWarsUiState {
    data object Loading : StarWarsUiState
    data class Success(val characters: List<StarWarsCharacter>) : StarWarsUiState
    data class Error(val message: String) : StarWarsUiState
}

class StarWarsViewModel : ViewModel() {

    private val repository = StarWarsRepository()

    private val _uiState = MutableStateFlow<StarWarsUiState>(StarWarsUiState.Loading)
    val uiState: StateFlow<StarWarsUiState> = _uiState.asStateFlow()

    init {
        loadCharacters()
    }

    fun loadCharacters() {
        _uiState.value = StarWarsUiState.Loading

        viewModelScope.launch {
            try {
                val characters = repository.getCharacters()
                _uiState.value = StarWarsUiState.Success(characters)
            } catch (exception: Exception) {
                _uiState.value = StarWarsUiState.Error(
                    message = "No se pudieron cargar los personajes. Revisa tu conexión a internet."
                )
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    StarWarsApp()
                }
            }
        }
    }
}

@Composable
fun StarWarsApp(
    viewModel: StarWarsViewModel = viewModel()
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 760.dp)
                .padding(16.dp)
        ) {
            Text(
                text = "Personajes de Star Wars",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Datos obtenidos desde SWAPI usando Retrofit, Coroutines, Repository y Coil.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (val state = uiState.value) {
                is StarWarsUiState.Loading -> {
                    LoadingScreen()
                }

                is StarWarsUiState.Error -> {
                    ErrorScreen(
                        message = state.message,
                        onRetry = {
                            viewModel.loadCharacters()
                        }
                    )
                }

                is StarWarsUiState.Success -> {
                    StateMessage(
                        title = "Estado: Éxito",
                        description = "Los personajes se cargaron correctamente desde la API pública."
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CharactersList(
                        characters = state.characters
                    )
                }
            }
        }
    }
}
@Composable
fun StateMessage(
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun LoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StateMessage(
            title = "Estado: Cargando",
            description = "La aplicación está solicitando los personajes a la API."
        )

        Spacer(modifier = Modifier.height(40.dp))

        CircularProgressIndicator()

        Spacer(modifier = Modifier.height(12.dp))

        Text(text = "Cargando personajes...")
    }
}

@Composable
fun ErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StateMessage(
            title = "Estado: Error",
            description = "Ocurrió un problema al intentar obtener la información desde internet."
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "Error",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onRetry
        ) {
            Text(text = "Reintentar")
        }
    }
}

@Composable
fun CharactersList(
    characters: List<StarWarsCharacter>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(characters) { character ->
            CharacterCard(character = character)
        }
    }
}

@Composable
fun CharacterCard(
    character: StarWarsCharacter
) {
    val imageUrl = getGenericCharacterImageUrl(character.name)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CharacterImage(
                imageUrl = imageUrl,
                characterName = character.name
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Género: ${character.gender}",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = "Nacimiento: ${character.birthYear}",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = "Altura: ${character.height} cm",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = "Peso: ${character.mass} kg",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = "Ojos: ${character.eyeColor}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun CharacterImage(
    imageUrl: String,
    characterName: String
) {
    val context = LocalContext.current

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(imageUrl)
            .crossfade(true)
            .build(),
        contentDescription = "Imagen de $characterName",
        contentScale = ContentScale.Crop,
        loading = {
            ImageLoadingBox()
        },
        error = {
            BackupCharacterImage(characterName = characterName)
        },
        modifier = Modifier
            .size(95.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}
@Composable
fun BackupCharacterImage(
    characterName: String
) {
    val context = LocalContext.current
    val backupUrl = getBackupAvatarUrl(characterName)

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(backupUrl)
            .crossfade(true)
            .build(),
        contentDescription = "Imagen genérica de $characterName",
        contentScale = ContentScale.Crop,
        loading = {
            ImageLoadingBox()
        },
        error = {
            Box(
                modifier = Modifier
                    .size(95.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sin\nimagen",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        modifier = Modifier
            .size(95.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}

fun getBackupAvatarUrl(characterName: String): String {
    val encodedName = Uri.encode(characterName)
    return "https://robohash.org/$encodedName.png?set=set1&size=128x128"
}

@Composable
fun ImageLoadingBox() {
    Box(
        modifier = Modifier
            .size(95.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun ImageFallback() {
    Box(
        modifier = Modifier
            .size(95.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Imagen",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

fun getGenericCharacterImageUrl(characterName: String): String {
    return when (characterName) {
        "Luke Skywalker" -> "https://starwars-visualguide.com/assets/img/characters/1.jpg"
        "C-3PO" -> "https://starwars-visualguide.com/assets/img/characters/2.jpg"
        "R2-D2" -> "https://starwars-visualguide.com/assets/img/characters/3.jpg"
        "Darth Vader" -> "https://starwars-visualguide.com/assets/img/characters/4.jpg"
        "Leia Organa" -> "https://starwars-visualguide.com/assets/img/characters/5.jpg"
        "Owen Lars" -> "https://starwars-visualguide.com/assets/img/characters/6.jpg"
        "Beru Whitesun lars" -> "https://starwars-visualguide.com/assets/img/characters/7.jpg"
        "R5-D4" -> "https://starwars-visualguide.com/assets/img/characters/8.jpg"
        "Biggs Darklighter" -> "https://starwars-visualguide.com/assets/img/characters/9.jpg"
        "Obi-Wan Kenobi" -> "https://starwars-visualguide.com/assets/img/characters/10.jpg"

        else -> {
            val encodedName = Uri.encode(characterName)
            "https://ui-avatars.com/api/?name=$encodedName&background=6D4CB5&color=ffffff&size=128&bold=true"
        }
    }
}
# Arquitetura do Aplicativo Móvel (`:mobile`) — Pearl.gg

Este documento descreve a arquitetura em camadas, o fluxo de dados de ponta a ponta (backend Ktor → tela Compose), as decisões de gerenciamento de estado e persistência local, e a estratégia de testes do módulo `:mobile` em Kotlin Multiplatform (KMP).

---

## 1. Diagrama de Camadas (`presentation → domain ← data`)

A separação em três pacotes principais segue a regra de dependência da Clean Architecture: **`domain/` não depende de nenhuma biblioteca externa** (sem Compose, Ktor, DataStore ou Koin), enquanto **`data/`** e **`presentation/`** dependem de `domain/`, sendo conectados pelo módulo de injeção de dependências **`di/`** (Koin).

```mermaid
flowchart TB
    subgraph DI["di/ (Koin 4)"]
        AppModule["appModule\n(Json, HttpClient, DataStore, Repositórios, ViewModels)"]
    end

    subgraph Presentation["presentation/"]
        Screens["screens/\nMenuScreen · SearchScreen\nGameDetailScreen · ProfileScreen\nCreateReviewScreen"]
        Components["components/ & navigation/\nAppNavHost · LoadingState · ErrorState\nEmptyState · StaleDataBanner"]
        ViewModels["viewmodel/\nMenuViewModel · SearchViewModel\nGameDetailViewModel · ProfileViewModel\nCreateReviewViewModel"]
        UiState["state/\nUiState<T> (Loading | Empty | Success | Error)\nFailureMessageMapper"]
        Screens --> Components
        Screens --> ViewModels
        ViewModels --> UiState
    end

    subgraph Domain["domain/ (Kotlin Puro)"]
        Models["model/\nGame · Review · UserProfile\nCreateReviewInput · DomainResult<T>"]
        Failures["failure/\nAppFailure (NoConnection, InvalidResponse, NotFound, Unexpected)"]
        Validation["validation/\nReviewFormValidator"]
        RepoInterfaces["repository/\nGameRepository · ReviewRepository · UserRepository"]
    end

    subgraph Data["data/"]
        RepoImpls["repository/\nRemoteGameRepository · RemoteReviewRepository\nRemoteUserRepository"]
        Remote["remote/\nPearlApiClient · HttpClientFactory\nNetworkErrorMapper · DTOs & Mappers"]
        Local["local/\nDataStorePearlLocalCache\nDataStoreFactory (Okio Path)"]
        RepoImpls --> Remote
        RepoImpls --> Local
    end

    Presentation --> Domain
    Data --> Domain
    DI --> Presentation
    DI --> Data
    DI --> Domain
```

---

## 2. Caminho Completo de um Dado (Backend Ktor → Tela Compose)

Abaixo está o trajeto completo de uma listagem ou busca (ex.: `GET /games`, `GET /games/search?q=...` ou `POST /posts`) desde o servidor Ktor até a renderização declarativa no Compose:

1. **Disparo pela UI / Ciclo de Vida:** A rota no `AppNavHost` ([Navigation.kt](../mobile/src/commonMain/kotlin/gg/pearl/mobile/presentation/navigation/Navigation.kt)) resolve o ViewModel via `koinViewModel(...)`. A tela observa `viewModel.uiState.collectAsStateWithLifecycle()`.
2. **Orquestração no ViewModel:** No `init` (ou em ações como `onRetry()`, `onSearchQueryChange()`, `onSubmitReview()`), o ViewModel emite `UiState.Loading` em seu `MutableStateFlow` privado e executa a chamada em `viewModelScope`.
3. **Repositório Offline-First:** O repositório (`RemoteGameRepository`, `RemoteReviewRepository` ou `RemoteUserRepository`) aciona o `PearlApiClient`:
   * **Rede OK (HTTP 2xx):** `HttpClient` (`expectSuccess = true`, `ContentNegotiation` com `Json { ignoreUnknownKeys = true }`) desserializa os DTOs (`PageResponseDto<GameDto>`, `PostDto`, `UserDto`), o repositório grava o snapshot JSON no `DataStorePearlLocalCache`, converte DTO → Domínio (`toDomain()`) e retorna `DomainResult.Success(data, isStale = false)`.
   * **Falha de Rede com Cache (`UnresolvedAddressException` / `IOException` / `HttpRequestTimeoutException`):** O `NetworkErrorMapper` classifica como `AppFailure.NoConnection`; o repositório lê o último JSON válido do DataStore e retorna `DomainResult.Success(cachedData, isStale = true)`.
   * **Falha sem Cache ou Erro de Servidor/JSON:** `ResponseException` (4xx/5xx) ou `SerializationException` viram `AppFailure.InvalidResponse` (ou `AppFailure.NotFound` para HTTP 404); ausência de rede sem cache retorna `AppFailure.NoConnection`.
4. **Atualização do Estado e Renderização Exaustiva:** O ViewModel converte `DomainResult` para `UiState.Empty`, `UiState.Success(data, isStale)` ou `UiState.Error(failure, failure.toUserMessage())`. A tela utiliza `when (uiState)` **sem cláusula `else`**:
   * `Loading`: exibe `LoadingState` com `CircularProgressIndicator` e `contentDescription` acessível;
   * `Empty`: exibe `EmptyState` com mensagem e botão de ação;
   * `Success`: exibe os componentes e, quando `isStale == true`, renderiza o `StaleDataBanner` avisando que os dados locais podem estar desatualizados;
   * `Error`: exibe `ErrorState` com mensagem específica para o tipo de falha e botão `"Tentar de novo"`.

```mermaid
sequenceDiagram
    actor User as Usuário
    participant Screen as Compose Screen
    participant VM as ViewModel (StateFlow)
    participant Repo as RemoteRepository
    participant API as PearlApiClient (Ktor)
    participant Cache as DataStore Local Cache

    User->>Screen: Abre tela / clica "Tentar de novo"
    Screen->>VM: observando uiState (collectAsStateWithLifecycle)
    VM-->>Screen: UiState.Loading
    VM->>Repo: getGames()
    Repo->>API: GET /games

    alt Rede disponível (HTTP 200)
        API-->>Repo: PageResponseDto<GameDto>
        Repo->>Cache: saveGames(json)
        Repo-->>VM: DomainResult.Success(games, isStale = false)
        VM-->>Screen: UiState.Success(data, isStale = false)
    else Sem conexão + Cache existente
        API--xRepo: IOException / UnresolvedAddressException
        Repo->>Cache: loadGames()
        Cache-->>Repo: List<GameDto>
        Repo-->>VM: DomainResult.Success(games, isStale = true)
        VM-->>Screen: UiState.Success(data, isStale = true) + StaleDataBanner
    else Sem conexão (sem cache) ou Erro HTTP/JSON
        API--xRepo: IOException / ResponseException / SerializationException
        Repo-->>VM: DomainResult.Failure(AppFailure)
        VM-->>Screen: UiState.Error(failure, message) + botão "Tentar de novo"
    end
```

### Persistência sob Demanda em Avaliações (`POST /posts`)

Ao avaliar um jogo vindo da busca integrada (`GET /games/search?q=...` via `ingestor-go` + IGDB) que ainda não possui `UUID` no PostgreSQL, o `RemoteReviewRepository` envia `gameId = null` e o objeto `game` completo no corpo de `POST /posts`, permitindo que o backend persista o jogo de forma idempotente pelo `externalId` antes de registrar a avaliação. Se o envio falhar, o `CreateReviewViewModel` preserva todos os campos digitados e exibe apenas `submitError`.

---

## 3. Justificativas das Escolhas Arquiteturais

### Gerenciamento de Estado: `ViewModel` + `StateFlow` + `sealed interface UiState<out T>`
* **Ciclo de vida multiplataforma:** Com `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose`, os ViewModels sobrevivem a recomposições e mudanças de configuração mantendo o estado fora de `remember`.
* **Fluxo Unidirecional de Dados (UDF):** O estado mutável fica encapsulado em `private val _uiState = MutableStateFlow(...)`, enquanto a UI consome `StateFlow` imutável com `collectAsStateWithLifecycle()`.
* **Segurança em tempo de compilação:** A `sealed interface UiState<out T>` com os 4 estados obrigatórios (`Loading`, `Empty`, `Success`, `Error`) somada ao `when` sem `else` garante que qualquer novo estado adicionado no futuro gere erro de compilação até ser tratado em todas as telas.

### Persistência Local: `DataStore Preferences` (`datastore-preferences-core`)
* **Portabilidade KMP real:** Utiliza caminhos Okio (`PreferenceDataStoreFactory.createWithPath`) fornecidos via `expect`/`actual` `getLocalStorageDir()`:
  * **Android:** `context.filesDir` (inicializado na `MainActivity`);
  * **Desktop:** `${user.home}/.pearl-mobile`;
  * **iOS:** `NSDocumentDirectory`.
* **Simplicidade e segurança assíncrona:** Para cache offline de snapshots JSON das respostas da API, o DataStore evita boilerplate de migrações SQL, já opera nativamente com Coroutines/Flow e previne condições de corrida em disco através de instância singleton por arquivo.

### Injeção de Dependências: `Koin 4` (`koin-core`, `koin-compose-viewmodel`)
* Centraliza o grafo de dependências em `appModule` (`commonMain/kotlin/gg/pearl/mobile/di/AppModule.kt`), permite passagem de argumentos de rota com `parametersOf(...)` e possibilita substituir repositórios reais por dublês tanto em `DiModuleTest` quanto em testes de UI com `KoinApplication`.

---

## 4. Estratégia de Testes Automatizados e CI

* **Validação de DI (`DiModuleTest`):** Sobe o `appModule` real e verifica resolução singleton dos repositórios e instanciação dos 5 ViewModels.
* **Camada de Dados (`RemoteRepositoryTest`):** Usa Ktor `MockEngine` + DataStore real em diretório isolado cobrindo sucesso com gravação em cache, modo offline com cache (`isStale = true`), modo offline sem cache (`AppFailure.NoConnection`), erro HTTP 500, JSON malformado, busca IGDB e `POST /posts` sob demanda.
* **ViewModels (`ViewModelTest`):** Usa `kotlinx-coroutines-test` (`StandardTestDispatcher`) + **Turbine** (`uiState.test { awaitItem() }`) cobrindo `Loading → Success`, `Loading → Empty`, `NoConnection`, `InvalidResponse`, `isStale`, busca/filtros, `onRetry()` e preservação de formulário em falha de envio.
* **Interface (`ScreenUiTest`):** Usa `runComposeUiTest` interagindo por texto e `contentDescription` sobre todas as telas principais, validação inválida/válida do formulário, estados de erro/vazio e navegação entre abas e detalhes.
* **CI (`.github/workflows/ci.yml`):** O job `mobile-kmp` instala `libgl1`, `libegl1` e `libfontconfig1` no `ubuntu-latest` antes de rodar `./gradlew :mobile:desktopTest --no-daemon`.

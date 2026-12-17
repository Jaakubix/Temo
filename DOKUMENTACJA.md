# MovieShelf: co jest w którym pliku

Kod aplikacji leży w `MovieShelf/app/src/main/java/com/movieshelf/app/`. Wszystkie ścieżki do plików `.kt` poniżej zaczynają się od tego folderu.

## Szukam funkcji: który plik otworzyć

Zwykle działają razem trzy pliki: ekran (`Screen`) pokazuje przyciski, `ViewModel` reaguje na kliknięcie, a `Repository` pobiera lub zapisuje dane.

| Co robi aplikacja | Ekran | Logika | Dane |
| --- | --- | --- | --- |
| Logowanie i rejestracja | `ui/auth/LoginScreen.kt` | `AuthViewModel.kt`: `signIn()`, `register()` | `AuthRepository.kt` |
| Wejście jako gość | `ui/auth/LoginScreen.kt` | `AuthViewModel.kt`: `continueAsGuest()` | brak |
| Lista filmów i zakładki | `ui/shelf/ShelfScreen.kt` | `ShelfViewModel.kt`: `filter()` | `ShelfRepository.kt`: `observeAll()` |
| Wyszukiwanie filmu | `ui/search/SearchScreen.kt` | `SearchViewModel.kt`: `onQueryChange()`, `performSearch()` | `MovieRepository.kt`: `searchMovies()` |
| Dodanie znalezionego filmu | `ui/search/SearchScreen.kt` | `SearchViewModel.kt`: `addMovie()` | `ShelfRepository.kt`: `addFromTmdb()` |
| Dodanie filmu ręcznie | `ui/search/SearchScreen.kt` | `SearchViewModel.kt`: `addManual()` | `ShelfRepository.kt`: `addManual()` |
| Szczegóły filmu | `ui/detail/DetailScreen.kt` | `DetailViewModel.kt`: `movie` | `ShelfRepository.kt`: `observeById()` |
| Ulubione | `ui/detail/DetailScreen.kt` | `DetailViewModel.kt`: `toggleFavorite()` | `ShelfRepository.kt`: `toggleFavorite()` |
| Oznaczenie jako obejrzany | `ui/detail/DetailScreen.kt` | `DetailViewModel.kt`: `markWatched()` | `ShelfRepository.kt`: `markWatched()` |
| Ocena, notatka, status | `ui/edit/EditScreen.kt` | `EditViewModel.kt`: `save()` | `ShelfRepository.kt`: `update()` |
| Usunięcie filmu | `ui/edit/EditScreen.kt` | `EditViewModel.kt`: `delete()` | `ShelfRepository.kt`: `delete()` |
| Miejsce seansu z GPS | `ui/edit/EditScreen.kt` | `EditViewModel.kt`: `fetchGps()` | `LocationProvider.kt`: `getCurrentLocation()` |
| Losowanie filmu (Shaker) | `ui/shaker/ShakerScreen.kt` | `ShakerViewModel.kt`: `shake()` | `MovieRepository.kt`: `getRandomMovie()` |

Pliki `ViewModel` są w tym samym folderze co ich ekran. Pliki `Repository` są w `data/repository/`, a `LocationProvider.kt` w `sensors/`.

## Ekrany: folder `ui/`

Każdy ekran ma własny folder z wyglądem (`Screen`) i logiką (`ViewModel`).

| Plik | Co w nim jest |
| --- | --- |
| `ui/auth/LoginScreen.kt` | Wygląd ekranu logowania |
| `ui/auth/AuthViewModel.kt` | Logowanie, rejestracja, tryb gościa, wylogowanie, komunikaty błędów |
| `ui/shelf/ShelfScreen.kt` | Wygląd półki, czyli głównego ekranu |
| `ui/shelf/ShelfViewModel.kt` | Lista filmów z bazy i podział na zakładki |
| `ui/search/SearchScreen.kt` | Wygląd wyszukiwarki i pasek braku internetu |
| `ui/search/SearchViewModel.kt` | Szukanie z opóźnieniem 400 ms i dodawanie filmów |
| `ui/search/SearchUiState.kt` | Możliwe stany wyszukiwarki: ładowanie, wyniki, pusto, błąd, brak sieci |
| `ui/detail/DetailScreen.kt` | Wygląd szczegółów filmu |
| `ui/detail/DetailViewModel.kt` | Ulubione i „obejrzany” |
| `ui/edit/EditScreen.kt` | Formularz edycji i prośba o zgodę na GPS |
| `ui/edit/EditViewModel.kt` | Zapis, usuwanie i pobieranie lokalizacji |
| `ui/shaker/ShakerScreen.kt` | Wygląd i animacja losowania |
| `ui/shaker/ShakerViewModel.kt` | Losowanie filmu i dodanie go na półkę |

### Nawigacja

| Plik | Co w nim jest |
| --- | --- |
| `ui/navigation/MovieShelfApp.kt` | Wybiera, który ekran pokazać. Bez logowania pokazuje `LoginScreen` |
| `ui/navigation/NavViewModel.kt` | Pamięta obecny ekran i historię: `navigate()`, `goBack()`, `goHome()` |
| `ui/navigation/AppRoute.kt` | Lista wszystkich ekranów |

### Wspólne elementy wyglądu

| Plik | Co w nim jest |
| --- | --- |
| `ui/components/MsChrome.kt` | Przyciski, dolny pasek, zakładki półki, logo |
| `ui/components/ShelfMovieRow.kt` | Jeden film na liście półki |
| `ui/components/MovieSearchRow.kt` | Jeden film w wynikach wyszukiwania |
| `ui/components/StatePanels.kt` | Panele: ładowanie, brak sieci, błąd, brak wyników |
| `ui/components/PosterPlaceholder.kt` | Zastępczy obrazek, gdy nie ma plakatu |
| `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` | Kolory, czcionki i motyw całej aplikacji |

## Dane: folder `data/`

Półka jest zapisana w telefonie (Room), a wyszukiwane filmy przychodzą z internetu (TMDb przez Retrofit).

### Repozytoria

| Plik | Co w nim jest |
| --- | --- |
| `data/repository/ShelfRepository.kt` | Dodawanie, zmiana i usuwanie filmów na półce |
| `data/repository/MovieRepository.kt` | Pobieranie filmów z TMDb i zamiana błędów na komunikaty |
| `data/repository/AuthRepository.kt` | Logowanie przez Firebase |

### Baza w telefonie (Room)

| Plik | Co w nim jest |
| --- | --- |
| `data/local/MovieEntity.kt` | Tabela `movies` i jej kolumny |
| `data/local/MovieDao.kt` | Zapytania do bazy: odczyt, `insert()`, `update()`, `deleteById()` |
| `data/local/MovieDatabase.kt` | Utworzenie bazy `movieshelf.db` |

### Internet (TMDb)

| Plik | Co w nim jest |
| --- | --- |
| `data/api/TmdbApiService.kt` | Dwa zapytania: szukanie i popularne filmy |
| `data/api/RetrofitClient.kt` | Ustawienia połączenia z TMDb |
| `network/NetworkMonitor.kt` | Sprawdza, czy jest internet |
| `network/ApiResult.kt` | Wynik zapytania: sukces, błąd albo brak sieci |

### Modele, czyli kształt danych

| Plik | Co w nim jest |
| --- | --- |
| `data/model/TmdbDtos.kt` | Film w takiej postaci, w jakiej przysyła go TMDb |
| `data/model/Movie.kt` | Film z wyszukiwarki |
| `data/model/ShelfMovie.kt` | Film na półce: z oceną, notatką i miejscem |
| `data/model/MovieStatus.kt` | Statusy „Do obejrzenia” i „Obejrzany” |
| `data/model/TmdbGenres.kt` | Zamiana numeru gatunku na polską nazwę |

## Czujniki i start aplikacji

Aplikacja startuje w `MovieShelfApplication.kt`, a pierwszy widok tworzy `MainActivity.kt`.

| Plik | Co w nim jest |
| --- | --- |
| `MovieShelfApplication.kt` | Rusza jako pierwszy i tworzy `AppContainer` |
| `MainActivity.kt` | Włącza motyw i pokazuje `MovieShelfApp` |
| `di/AppContainer.kt` | Tworzy bazę, repozytoria i GPS w jednym miejscu |
| `ui/AppViewModelFactory.kt` | Tworzy każdy `ViewModel` i daje mu potrzebne repozytoria |
| `sensors/LocationProvider.kt` | Pobiera położenie z GPS i zamienia je na adres |
| `sensors/ShakeDetector.kt` | Wykrywa potrząśnięcie telefonem |

## Pliki konfiguracji

Te pliki nie zawierają logiki aplikacji, tylko jej ustawienia. Ścieżki zaczynają się od folderu `MovieShelf/`.

| Plik | Co w nim jest |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Uprawnienia (internet, GPS) i ekran startowy |
| `app/build.gradle.kts` | Lista bibliotek i wersje Androida |
| `app/google-services.json` | Połączenie z projektem Firebase |
| `local.properties` | Klucz do TMDb. Nie trafia na GitHuba |
| `app/src/main/res/values/` | Nazwa aplikacji, kolory i motyw startowy. Napisy z ekranów są wpisane w plikach `.kt` |
| `app/src/main/res/font/` | Czcionki Outfit i Space Grotesk |

Folder `ui/` w głównym katalogu repozytorium, obok `MovieShelf/`, to makieta wyglądu w HTML. Nie jest częścią aplikacji.

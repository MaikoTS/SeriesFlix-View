# SeriesFlix View

![Release](https://img.shields.io/github/v/release/MaikoTS/SeriesFlix-View)
![Downloads](https://img.shields.io/github/downloads/MaikoTS/SeriesFlix-View/total)
![License](https://img.shields.io/github/license/MaikoTS/SeriesFlix-View)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-purple?logo=kotlin)

Aplicativo Android nativo em WebView para visualização do site SeriesFlix em modo tela cheia (landscape), com bloqueio de anúncios em duas camadas e interface mínima.

## 📸 Screenshots

| Pagina inicial | Catalogo |
| :---: | :---: |
| ![Pagina inicial](docs/screenshots/tela-inicio.png) | ![Catalogo](docs/screenshots/catalogo-de-filmes-e-series.png) |

| Categorias | Bloqueador de anuncios |
| :---: | :---: |
| ![Categorias](docs/screenshots/categorias.png) | ![Sem anuncios](docs/screenshots/bloqueador-anuncios.png) |

| Player em tela cheia |
| :---: |
| ![Player](docs/screenshots/player-em-tela-cheia.png) |


## Funcionalidades

- WebView em tela cheia (fullscreen imersivo), travado em `sensorLandscape`
- Reprodução de vídeo em fullscreen nativo (suporte a players HTML5/iframe)
- Bloqueio de anúncios:
  - Nível de rede (`shouldInterceptRequest`) com lista de hosts/padrões
  - Nível de DOM (JavaScript/CSS injetado) para banners, popups e overlays
- Proteção contra remoção acidental de conteúdo (elenco, sinopse, direção etc.)
- Tela de erro amigável com botões "Tentar novamente" e "Voltar ao início"
- Verificação de conectividade antes de carregar
- Ícone adaptativo (Android 8+) + suporte a tema monocromático (Android 13+)
- Tratamento de links externos (abre no navegador padrão)
- Back moderno (Android 13+) e compatibilidade com versões anteriores

## Estrutura principal

- `app/AtividadePrincipal.kt` — Activity principal (WebView, fullscreen, erros)
- `app/ui/GerenciadorTelaCheia.kt` — imersão fullscreen por API
- `app/webview/ConfiguradorWebView.kt` — configurações de segurança/JS/DOM
- `app/webview/NavegadorWebClient.kt` — navegação, interceptação e injeção de adblock
- `app/webview/PlayerWebChromeClient.kt` — fullscreen de vídeo
- `app/webview/AdBlocker.kt` — regras de bloqueio por rede
- `app/webview/EstiloWebView.kt` — CSS injetado
- `app/webview/BloqueadorInteracao.kt` — desativa clique longo/feedback tátil
- Utilitários opcionais de diagnóstico (comentados por padrão): `CrashLogger`, `AdDebugLogger`, `MediaLinkExtractor`

## Requisitos

- Android mínimo: API 23 (Android 6.0)
- Compilação: API 37 (ajuste conforme seu SDK/AGP)
- Kotlin + Gradle (KTS)

## Como compilar

```bash
./gradlew assembleDebug
```

## Permissões

- `INTERNET`
- `ACCESS_NETWORK_STATE`

Nenhuma permissão perigosa é solicitada em tempo de execução.

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE) para mais detalhes.

## Aviso legal

Este projeto é um cliente WebView independente, sem vínculo com o site exibido. Todo o conteúdo é carregado diretamente da fonte original. O uso é de responsabilidade do usuário e destinado a fins pessoais/educacionais.

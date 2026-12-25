# MK EDITOR — Documentação do Projeto

> Documento de referência do estado atual do projeto. Atualize este arquivo sempre que a estrutura, as decisões técnicas ou os recursos implementados mudarem.

## 1. Visão geral

**MK EDITOR** é um aplicativo Android nativo de edição de vídeos, com interface profissional e foco em oferecer ferramentas de edição diretamente no dispositivo.

| Item | Configuração |
|---|---|
| Nome do aplicativo | MK EDITOR |
| Categoria | Editor de vídeos |
| Plataforma | Android |
| IDE | JsStudio |
| Linguagem principal | Kotlin |
| Interfaces | XML e Kotlin |
| Estilo visual | Profissional (dark) |
| Estratégia de dependências | APIs nativas; evitar dependências externas |
| Estado atual | Home + Editor com preview, trim e exportação de trecho (MVP) |

## 2. Configuração técnica atual

| Item | Valor |
|---|---|
| Gradle Wrapper | 9.9.3 |
| Android Gradle Plugin (AGP) | 9.5.3 |
| Kotlin | 2.4.20 |
| `compileSdk` | 37 |
| `targetSdk` | 37 |
| `minSdk` | 23 |
| `namespace` | `app` |
| `applicationId` | `app.maikots.editor` |
| Java source/target | 11 |
| Kotlin JVM target | 11 |
| DSL | Kotlin DSL (`.gradle.kts`) |
| Catálogo de versões | `gradle/libs.versions.toml` |

### Plugins

- `libs.plugins.android.application`
- `libs.plugins.kotlin.android`

### Dependências

O projeto mantém **zero dependências externas** (prioriza APIs do Android SDK).

> Observação: não atualizar AGP, Gradle, Kotlin ou SDK sem testar a compatibilidade no ambiente JsStudio.

## 3. Configuração Gradle (referência)

### `gradle/libs.versions.toml`

```toml
[versions]
agp = "9.5.3"
kotlin = "2.4.20"

[libraries]

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
```

### `app/build.gradle.kts`

- `namespace = "app"`
- `compileSdk = 37`
- `applicationId = "app.maikots.editor"`
- `minSdk = 23` / `targetSdk = 37`
- `JavaVersion.VERSION_11` / `jvmTarget = JVM_11`

### `settings.gradle.kts`

- Repositórios: `google()`, `mavenCentral()`, `gradlePluginPortal()` (pluginManagement)
- `RepositoriesMode.FAIL_ON_PROJECT_REPOS`
- `rootProject.name = "MK EDITOR"`
- `include(":app")`

### `gradle.properties`

Configurações atuais incluem otimizações de build e AndroidX (`android.useAndroidX=true`), com `org.gradle.jvmargs=-Xmx512m ...` no ambiente atual.

### `gradle-wrapper.properties`

```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip
```

## 4. Estado real da implementação

### Implementado

- **Tela inicial (Home)** em XML + Kotlin (`AtividadePrincipal`)
  - Cards "Criar novo projeto" e "Continuar editando"
  - Animação de clique
  - Navegação para o editor
  - Exibição do último projeto/vídeo salvo (nome) quando disponível

- **Editor (`EditorActivity`)** em XML + Kotlin
  - Importação de vídeo via `ACTION_OPEN_DOCUMENT` (`video/*`)
  - Preview com `VideoView`
  - Play/pause e avanço/retrocesso de 5s
  - Exibição de tempo atual/duração
  - Importação de áudio (seleção e exibição do nome; mixagem ainda não implementada)
  - Definição de trecho de corte (Início/Fim/Limpar)
  - Reprodução respeitando o trecho selecionado (loop dentro do trecho)
  - Exportação do trecho selecionado para MP4 usando APIs nativas (`MediaExtractor` + `MediaMuxer`)
  - Persistência simples do último projeto (URI/nome/trim) via `SharedPreferences`

- **Manifesto**
  - `AtividadePrincipal` como launcher
  - `EditorActivity` declarada
  - Sem permissões desnecessárias no estado atual (usa SAF/Open Document)

### Parcial / próximo passo

- Timeline visual ainda é estática (sem régua dinâmica e sem blocos de clipe proporcionais)
- Faixa de áudio é apenas visual (sem sincronização/mixagem no preview/export)
- Ferramentas de texto, filtros, velocidade e camadas são placeholders
- Sem gerenciamento de múltiplos projetos (apenas "último projeto")
- Sem miniaturas/thumbnails na timeline

## 5. Estrutura principal

```text
app/src/main/
  AndroidManifest.xml
  java/app/
    AtividadePrincipal.kt
    EditorActivity.kt
  res/
    layout/
      activity_principal.xml
      activity_editor.xml
    drawable/
      bg_button_primary.xml
      bg_card.xml
      bg_card_new.xml
      bg_footer.xml
      bg_icon_project.xml
      ic_launcher_background.xml
      ic_launcher_foreground.xml
    values/
      colors.xml
      strings.xml
      styles.xml
```

## 6. Fluxo atual do usuário

1. Abre o app na Home (`AtividadePrincipal`).
2. Toca em **Criar novo projeto** (ou **Continuar editando** se houver último vídeo salvo).
3. No editor, toca na faixa de vídeo para importar um arquivo.
4. Reproduz/pausa e ajusta posição com os botões de controle.
5. Define o trecho com **Início** e **Fim** (botões da barra de ferramentas).
6. Exporta o trecho com **EXPORTAR** (ou toque longo em **Início**).

## 7. Detalhes técnicos importantes

- **Sem dependências externas**: apenas Android SDK.
- **Importação de mídia**: `Intent.ACTION_OPEN_DOCUMENT` + `takePersistableUriPermission` (quando disponível).
- **Preview**: `VideoView`.
- **Corte/Exportação (MVP)**:
  - `MediaExtractor` lê faixas de vídeo/áudio do arquivo original.
  - `MediaMuxer` grava um novo MP4 contendo o intervalo selecionado.
  - `MediaMetadataRetriever` é usado para preservar rotação quando possível.
- **Persistência local**: `SharedPreferences` para último vídeo e pontos de corte.
- **Saída exportada**: pasta `exports/` no diretório externo privado do app (`getExternalFilesDir(null)`), com nome `mk_editor_yyyyMMdd_HHmmss.mp4`.

## 8. Limitações conhecidas (MVP)

- O corte é baseado em amostragem/seek por keyframe do extractor (pode haver pequena imprecisão no início dependendo do vídeo).
- A exportação copia faixas (remux) dentro do intervalo; não há reencode, transições, filtros ou sobreposição de áudio.
- A seleção de áudio não entra na exportação ainda (apenas UI/estado visual).
- A UI da timeline não representa o trim visualmente (apenas texto de trecho).

## 9. Próximos passos recomendados

1. **Timeline real**
   - Mostrar duração real e região de corte na régua/faixa.
   - Permitir arrastar handles de início/fim.

2. **Projeto completo**
   - Salvar múltiplos projetos (JSON em armazenamento interno).
   - Tela/lista de projetos recentes.

3. **Áudio**
   - Vincular faixa de áudio ao projeto.
   - Definir estratégia de mixagem (reencode com `MediaCodec` quando necessário).

4. **Ferramentas de edição**
   - Texto sobre vídeo (overlay) e renderização.
   - Filtros/velocidade com pipeline de reencode.

5. **Qualidade/robustez**
   - Melhor feedback de progresso de exportação.
   - Tratamento de erros por codec/formato e testes em vídeos variados.

## 10. Observações de manutenção

- Manter a restrição de **sem bibliotecas externas** sempre que possível.
- Ao adicionar recursos, atualizar este README com:
  - arquivos novos/alterados
  - fluxo do usuário
  - limitações conhecidas
  - próximos passos

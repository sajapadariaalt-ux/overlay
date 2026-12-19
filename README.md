# Manus Chat Flutuante (MVP)

App Android nativo em Kotlin com um pequeno núcleo Rust via JNI. Inclui conversas locais, renomear e excluir chats, seleção múltipla, limite configurável, endpoint OpenAI-compatible e chave guardada criptografada no aparelho, mini navegador e painel flutuante arrastável/redimensionável.

## Caminho recomendado: Termux envia; GitHub Actions compila

O projeto já traz `.github/workflows/android.yml`. Nesse fluxo o Termux não precisa ter Android SDK/NDK: o GitHub prepara as ferramentas, compila as bibliotecas Rust e gera APKs separados para ARM 32 bits (`armeabi-v7a`) e ARM 64 bits (`arm64-v8a`).

1. Baixe o ZIP do projeto no celular e extraia-o em uma pasta acessível pelo Termux. Para acesso a Downloads, execute `termux-setup-storage` e conceda a permissão.
2. Instale as ferramentas:

```sh
pkg update -y
pkg install git unzip -y
```

3. Abra o GitHub pelo app/navegador e crie um repositório vazio, de preferência privado (não adicione README/licença no site). No Termux, entre na pasta extraída e envie os arquivos. Troque `USUARIO` e `REPO` pelos seus:

```sh
cd ~/storage/downloads/manus-chat-overlay
# ajuste o caminho acima para onde você extraiu o ZIP
git init -b main
git add .
git commit -m "Primeira versão do app"
git remote add origin https://github.com/USUARIO/REPO.git
git push -u origin main
```

O push usa a autenticação GitHub já configurada no seu Termux. Se o repositório já existir e esta pasta já tiver um remote, não repita `git init` nem `git remote add`; basta `git add .`, `git commit -m "Atualiza app"` e `git push`.

4. No GitHub, abra o repositório → **Actions** → **Android APK**. Aguarde a execução ficar verde; abra-a e baixe o artefato `manus-chat-overlay-debug`. Ele contém dois APKs: escolha o arquivo com `armeabi-v7a` para celular ARM de 32 bits, ou `arm64-v8a` para aparelho ARM 64 bits. Não instale os dois juntos. Também dá para iniciar manualmente em **Actions → Android APK → Run workflow**.

Para cada atualização posterior, envie um novo commit para `main`; isso inicia outra compilação. O APK produzido por este workflow é **debug**, não release assinado para publicação na Play Store.

## Compilar tudo dentro do Termux (opcional/avançado)

Esse modo exige Android SDK e NDK instalados e licenciados, além do Gradle e do toolchain Rust para Android. Gradle/Rust sozinhos não bastam; a configuração do SDK/NDK varia por dispositivo. Com o ambiente já instalado e acessível por `ANDROID_HOME`:

```sh
pkg install openjdk-17 gradle rust clang make cmake
rustup default stable
bash scripts/build-termux.sh
```

Serão gerados `app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk` (ARM 32 bits) e `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk` (ARM 64 bits). Para seu aparelho, instale o `armeabi-v7a`. Se houver erro de SDK/NDK/target Android, use o fluxo GitHub Actions acima, que configura as ferramentas de build.

## Primeira abertura e limites

1. Abra **Configurar API** e informe URL base, modelo e API key de um provedor compatível com OpenAI Chat Completions. O app não possui integração direta com uma chave interna do Manus; não coloque credenciais privadas do Manus nele.
2. Conceda notificações e permissão de **Exibir sobre outros apps** e ative o botão flutuante. A notificação persistente permite parar o serviço.
3. O app usa foreground service, `START_STICKY` e receiver de boot/atualização quando habilitado. Android e fabricantes podem impedir a retomada após **Forçar parada**, revogação de permissão, restrição de bateria ou outras políticas do sistema; execução ininterrupta não é garantida.
4. Conversas e configurações ficam no aparelho; as mensagens enviadas à IA vão para o endpoint escolhido. O mini navegador dedicado usa a conexão de rede do Android e mantém cookies no perfil WebView, separados do Chrome; login precisa ser feito nessa janela. O app agora detecta pedidos de conexão MCP/conector no chat e abre uma tela de autorização HTTPS em um mini navegador separado. O botão **Minimizar** manda o navegador para segundo plano sem encerrar a atividade; **Fechar** retorna ao app. No painel flutuante, **Minimizar** recolhe somente o painel e mantém a bolha para reabrir o mesmo histórico. A conversa e as mensagens ficam persistidas no SQLite.

**Limite importante:** esta versão implementa o fluxo visual de hand-off/autorização web, não um cliente MCP completo. Para conectar Rustudio de verdade, ainda é necessário conhecer o endpoint e o transporte MCP usados pelo servidor (por exemplo, Streamable HTTP/SSE), implementar a negociação de capabilities/tools e validar o mecanismo real de aprovação/token. O app não simula uma conexão nem afirma que o Rustudio foi conectado só por abrir o navegador.

O núcleo Rust passou em `cargo check`; o APK completo ainda precisa ser compilado pelo workflow e testado em Android real, sobretudo as permissões e o overlay em diferentes fabricantes.

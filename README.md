# Minhas Contas 💸

App Android (Kotlin + Jetpack Compose) para controlar contas e pagamentos, com build e release automáticos do APK via GitHub Actions e atualização dentro do app.

## Funcionalidades
- **Cadastro de contas**: nome, categoria (com ícone), cor, valor, observação
- **Tipos**: única, parcelada (N parcelas) ou mensal/recorrente
- **Parcelas geradas automaticamente** com data de vencimento certa (respeita meses mais curtos)
- **Marcar como pago** por mês/parcela (direto na tela inicial ou no detalhe da conta)
- **Resumo do mês**: total, pago, pendente, vencido, atrasadas (de qualquer mês), anel de progresso, navegação entre meses
- **Total geral**: quanto ainda falta pagar somando todas as parcelas de todas as contas (dashboard e gráficos)
- **Backup/restauração** em arquivo JSON (Ajustes)
- **Gráficos**: resumo do mês em cartões, barras dos últimos 6 meses (pago x pendente), rosca por categoria com percentuais, **gastos por conta/estabelecimento no mês** (contas com o mesmo nome são somadas, ex.: todas as compras da "Loja X") e visão geral de todas as contas
- **Lembretes no celular**: notificação diária no horário escolhido avisando o que vence em X dias (configurável por conta) e o que está atrasado
- **Atualização dentro do app**: em **Ajustes → Atualizações** o app consulta a última release do GitHub, baixa o APK com progresso, confere pacote/versão/assinatura e abre o instalador do Android
- Modo escuro automático, dados salvos localmente (Room/SQLite)

## Atualização dentro do app
A cada push/merge na `main` o GitHub Actions gera um novo build com `versionCode` igual ao número da execução e publica uma GitHub Release `v1.2.2-build.N` com o APK anexado.

No app instalado:
1. **Ajustes → Atualizações** consulta `https://api.github.com/repos/JacksonSantin/contas-app/releases/latest`.
2. Se o build da release for maior que o `versionCode` instalado, aparecem as notas, o tamanho do APK e o botão **Baixar e instalar**.
3. O app baixa o APK em HTTPS para o cache com progresso, confere se o pacote é `br.com.contas`, se o `versionCode` é maior e se a **assinatura SHA-256 é a mesma do app instalado** — e só então abre o instalador do Android via `FileProvider`.
4. Na primeira vez o Android pede permissão para "instalar apps desconhecidos" do Minhas Contas; o botão **Liberar permissão** abre essa tela e, ao voltar, o download pendente pode ser instalado.

Nada é baixado sem o usuário tocar no botão. Os dados continuam 100% locais no aparelho.

## Build e releases automáticos (GitHub Actions)
O workflow `.github/workflows/build.yml` roda em push/PR na `main` e:
1. compila `assembleDebug` e `assembleRelease` assinados com a keystore fixa;
2. sobe `ContasApp-debug.apk` e `ContasApp-release.apk` como artifacts;
3. em push/merge na `main`, cria uma **GitHub Release** com o APK anexado (`ContasApp-release.apk` e `ContasApp-1.2.2-build.N.apk`).

O `versionCode` de cada build é o número da execução do workflow (`github.run_number`) e o `versionName` padrão fica em `app/build.gradle.kts` (e no passo "Definir versão do build" do workflow).

**Secrets necessários** (Settings → Secrets and variables → Actions):
- `KEYSTORE_BASE64`: keystore de release em base64 (`base64 -w0 contas.jks`)
- `KEYSTORE_PASSWORD`: senha da keystore
- `KEY_ALIAS`: alias da chave
- `KEY_PASSWORD`: senha da chave

A keystore não fica no repositório. Guarde uma cópia segura: perder a chave impede atualizar o APK por cima sem desinstalar.

## Atualizar o app sem perder os dados
O Android só aceita instalar um APK **por cima** do já instalado se:
1. for o mesmo `applicationId` (`br.com.contas`);
2. tiver `versionCode` **maior** que o instalado (o CI já garante isso usando o número da execução);
3. for assinado com a **mesma chave** (os secrets do Actions garantem isso).

Use **Ajustes → Backup → Exportar** antes de trocar de celular ou reinstalar.

## Rodar localmente
Abra no Android Studio (Ladybug ou mais novo). Para gerar o APK pela linha de comando, use Gradle 8.9 com JDK 17 e a keystore configurada via variáveis `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`.

## Estrutura
```
app/src/main/java/br/com/contas/
├── atualizacao/     Atualizador (releases do GitHub, download, verificação e instalação)
├── data/            Room (Conta, Parcela), DAO, Repository, Prefs (DataStore)
├── notificacoes/    canal de notificação + WorkManager diário
├── ui/screens/      Home, Contas, Formulário, Detalhe, Gráficos, Ajustes e Atualizações
├── ui/components/   gráficos desenhados em Canvas
└── ContasViewModel.kt
.github/workflows/build.yml   pipeline que gera e publica o APK
```

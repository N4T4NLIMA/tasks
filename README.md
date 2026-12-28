# Tarefas

Aplicativo de tarefas para Android, simples e minimalista, feito em Kotlin e Jetpack Compose com Material 3.

## O que faz

- **Adição rápida em linguagem natural**, em português e inglês
- Listas (`#`), etiquetas (`*`) e prioridades (`p1` a `p4`)
- Datas, horários, lembretes, repetições e subtarefas
- Widgets
- Sincronização via **CalDAV**

### Adição rápida

Escreva tudo em uma frase:

```
Pagar aluguel todo dia 5 às 9h #casa *contas p1
```

| Você escreve | O app entende |
|---|---|
| `amanhã`, `sexta`, `15/01`, `daqui a 3 dias` | data |
| `18h`, `9:30`, `meio-dia` | horário |
| `todo dia`, `toda terça`, `a cada 2 semanas` | repetição |
| `#casa` | lista (precisa já existir) |
| `*contas`, `*(fim de semana)` | etiqueta |
| `p1`, `p2`, `p3`, `p4` | prioridade |

O símbolo `@` fica reservado para marcar pessoas no futuro.

## Como gerar o APK

**Pelo GitHub:** em **Actions > Gerar APK > Run workflow**, escolha a branch e baixe o arquivo `tasks-apk`.

**No computador** (JDK 25 e Android SDK):

```
./gradlew app:assembleGenericDebug
```

## Organização do código

| Pasta | Conteúdo |
|---|---|
| `app` | aplicativo Android |
| `kmp` | regras e telas compartilhadas |
| `data` | banco de dados local |
| `cert4android` | certificados do CalDAV |
| `composeApp`, `iosApp` | base para a versão iOS |

## Planos

1. Android (foco atual)
2. Web
3. iOS

## Licença

[GPL-3.0](LICENSE). Projeto modificado a partir do [Tasks.org](https://github.com/tasks/tasks) desde dezembro de 2026.

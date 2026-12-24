# ⏰ Agenda Alarme

> Transforma os compromissos do seu **Google Agenda** em **despertadores reais** no Android — com som, vibração e tela cheia mesmo com o celular bloqueado.

[![Versão](https://img.shields.io/badge/versão-v1.14-00BFA5?style=flat-square)](https://github.com/AndreFranciscoLeme/AgendaAlarme/releases/latest)
[![Plataforma](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Build](https://img.shields.io/github/actions/workflow/status/AndreFranciscoLeme/AgendaAlarme/build.yml?style=flat-square&label=build)](https://github.com/AndreFranciscoLeme/AgendaAlarme/actions)

---

## ✨ Principais recursos

- **Despertador real (`setAlarmClock`):** toca e vibra mesmo com a tela bloqueada ou em modo economia.
- **Filtro por agendas:** escolha exatamente quais agendas do Google Agenda devem gerar alarme (agendas excluídas somem automaticamente ao sincronizar).
- **Próximos alarmes organizados:** destaca os compromissos de **hoje** e mantém os próximos dias recolhidos.
- **Checklist guiado de 1 toque:** mostra **✅ OK** ou **⚠️ Abrir** para liberar *Bateria sem restrições* e *Alarmes e lembretes exatos*.
- **Teste rápido em 60 segundos:** botão para testar som, vibração e tela cheia sem criar evento na agenda.
- **Som personalizável:** escolha qualquer toque do celular, com **desligamento automático após 2 minutos** se ninguém parar.
- **Tema claro e escuro:** botão **☀️ / 🌙** no topo para alternar o visual, salvando sua preferência.
- **Atualização dentro do app:** o botão **Verificar atualização** baixa e instala a versão mais nova direto pelo GitHub Releases, sem precisar desinstalar (assinatura fixa).
- **Quase zero bateria:** acorda apenas 1 vez por hora para ler a agenda local — sem internet, sem GPS e sem servidor próprio.

---

## 📥 Download e instalação

1. Baixe a versão mais recente em [**Releases → Última versão**](https://github.com/AndreFranciscoLeme/AgendaAlarme/releases/latest).
2. Abra o arquivo `AgendaAlarme-vX.X.apk` no celular e toque em **Instalar** *(se o Android pedir, permita instalar desta fonte)*.
3. A partir da **`v1.9`**, todas as próximas versões atualizam **por cima** sem perder permissões nem configurações.

---

## ⚙️ Configuração inicial (importante para tocar bloqueado)

Por segurança, o Android (principalmente **Xiaomi / HyperOS**) exige algumas liberações manuais na primeira instalação:

1. Abra o app e siga o card **Liberar para tocar bloqueado**.
2. Ative **Bateria → Sem restrições** *(até aparecer ✅ OK)*.
3. Ative **Alarmes e lembretes exatos** *(até aparecer ✅ OK)*.
4. Em **Xiaomi / HyperOS**, libere também **Início automático** e **Mostrar na tela de bloqueio**.
5. Toque em **Testar alarme em 60 segundos**, bloqueie a tela e confirme que tocou e vibrou.

---

## 🛠️ Estrutura do projeto

```text
AgendaAlarme/
├── .github/workflows/   # Build automático do APK no GitHub Actions
├── app/
│   ├── src/main/        # Código Kotlin, layouts e ícone adaptativo
│   └── build.gradle.kts # Configuração Android e assinatura fixa
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

### Requisitos técnicos
- **Android:** 8.0+ (`minSdk 26`, `targetSdk 34`)
- **Linguagem:** Kotlin (Java 17)
- **Compilação:** feita automaticamente via **GitHub Actions** a cada `push` na branch principal.

---

## 📌 Notas

- Aplicativo feito de forma independente por **André Francisco Leme**.
- Sem coleta de dados, sem anúncios e sem acesso à internet além da consulta de atualização no GitHub Releases.

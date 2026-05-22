# Google Drive OAuth — Configuração do Meu Ponto

Este guia corrige o erro `403 access_denied` / "Acesso bloqueado: o app Meu Ponto não concluiu o
processo de verificação do Google" ao conectar o backup do Google Drive.

## Diagnóstico confirmado

- Projeto Firebase/Google Cloud esperado: `meuponto-54c95`
- Project number esperado: `330325447853`
- App release: `br.com.tlmacedo.meuponto`
- App debug: `br.com.tlmacedo.meuponto.debug`
- Versão atual do app: `versionName=1.2.7`, `versionCode=7`
- Escopo solicitado pelo app: `https://www.googleapis.com/auth/drive.file`
- O arquivo local `app/google-services.json` deve conter clientes OAuth Android para os dois
  packages.

## Configuração no Google Cloud

1. Abra o projeto `meuponto-54c95` no Google Cloud Console.
2. Acesse APIs & Services > Library e habilite a Google Drive API.
3. Acesse Google Auth Platform / OAuth consent screen.
4. Configure o app como External.
5. Use o nome `Meu Ponto`.
6. Preencha e-mails de suporte e contato do desenvolvedor.
7. Em Data Access / Scopes, declare apenas:
    - `https://www.googleapis.com/auth/drive.file`
8. Para testes, mantenha o app em Testing e adicione as contas em Test users, incluindo:
    - `tl.macedo@hotmail.com`
9. Para uso público, publique em In production quando a tela de consentimento estiver pronta.

Referências oficiais:

- Google Cloud — Manage App Audience: https://support.google.com/cloud/answer/15549945
- Google Drive API
  scopes: https://developers.google.com/workspace/drive/api/guides/api-specific-auth
- Google Cloud — OAuth app verification: https://support.google.com/cloud/answer/13461325

## Packages e fingerprints

Cadastre estes fingerprints no Firebase Console ou em OAuth Clients do Google Cloud.

### Debug local

- Package: `br.com.tlmacedo.meuponto.debug`
- SHA-1: `81:68:C2:36:65:75:98:3D:1A:52:77:B9:C2:E2:E1:8C:28:96:9C:C5`
- SHA-256:
  `94:4C:23:B2:7D:6D:90:3D:97:F8:7B:57:42:EE:D4:70:5B:E9:0C:2E:0C:C9:B1:E3:6A:87:7E:2E:8A:A3:6C:18`

### Release/upload key

- Package: `br.com.tlmacedo.meuponto`
- SHA-1: `A9:B3:4E:42:7B:DC:8D:78:7F:7B:87:FC:9D:3D:63:20:64:4A:DD:9C`
- SHA-256:
  `73:17:BB:2D:28:05:9A:03:DB:93:7A:13:95:FA:C4:33:30:99:B4:F6:B0:62:84:2A:1E:80:56:21:35:AB:FB:46`

### Google Play App Signing

Para builds instalados pela Play Store ou Internal Testing, cadastre também o certificado de
assinatura do Google Play:

1. Play Console > Setup > App integrity.
2. Copie SHA-1 e SHA-256 de App signing key certificate.
3. Cadastre esses fingerprints para `br.com.tlmacedo.meuponto`.

## Atualização do google-services.json

Depois de cadastrar os packages e fingerprints:

1. Firebase Console > Project settings > General > Your apps.
2. Baixe novamente o `google-services.json`.
3. Substitua o arquivo local em `app/google-services.json`.
4. Rode:

```bash
./gradlew :app:checkGoogleDriveOAuthConfig
```

A tarefa deve imprimir `Google Drive OAuth OK`. Se falhar, o JSON ainda está sem OAuth Android ou
aponta para outro projeto.

## Testes de aceite

Confirme o app instalado:

```bash
adb shell dumpsys package br.com.tlmacedo.meuponto | grep -E "versionName|versionCode"
adb shell dumpsys package br.com.tlmacedo.meuponto.debug | grep -E "versionName|versionCode"
```

Teste no app:

1. Abrir Backup e Dados.
2. Conectar Google Drive.
3. A tela de consentimento não deve mostrar "Acesso bloqueado".
4. O consentimento deve pedir apenas acesso a arquivos do Drive criados/abertos pelo app.
5. Criar um backup e confirmar que o arquivo aparece no Google Drive.

Se o app ainda estiver em Testing, a conta usada precisa estar em Test users.

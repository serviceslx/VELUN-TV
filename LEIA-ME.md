# VELUN TV: como gerar o APK pelo PC

1. Extraia o .zip.
2. Crie uma conta em github.com e um repositório **público** (botão "New").
3. No repositório: "uploading an existing file". Arraste **o conteúdo** da pasta MeuPlayer (não a pasta em si) e clique em "Commit changes".
4. Confira se apareceu a pasta `.github`. Se não apareceu: "Add file" > "Create new file", digite `.github/workflows/apk.yml`, cole o conteúdo desse arquivo e salve.
5. Abra a aba **Actions** e espere o "Gerar APK" terminar. Se ficar vermelho, abra, copie o erro e me envie.
6. Em **Releases** (lado direito da página inicial) baixe o `VelunTV.apk`.

## Instalar
- **Celular:** abra o APK e permita instalar de fontes desconhecidas.
- **TV (Android/Google TV, TV Box, Fire OS):** no app Downloader, digite
  `github.com/SEU_USUARIO/SEU_REPOSITORIO/releases/latest/download/VelunTV.apk`

**Para atualizar:** desinstale a versão anterior antes (cada compilação usa uma assinatura de teste diferente). Será preciso digitar o login de novo.

## Controles
- Segurar OK ou o dedo em um item: favoritar.
- Ao vivo, na TV: cima e baixo trocam de canal.

Nunca coloque seu usuário, senha ou link da lista nos arquivos do GitHub. Digite só dentro do app.

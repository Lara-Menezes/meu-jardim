# Meu Jardim

Módulo Android de identificação de plantas por fotografia com a Pl@ntNet. A tela permite capturar ou escolher uma foto, revisar a seleção e obter até cinco sugestões em ordem de confiança. A pontuação indica a confiança do serviço e deve ser usada como ponto de partida para confirmar a espécie.

## Configuração e execução

1. Abra a raiz do projeto no Android Studio. Use um Gradle JDK 17 ou 21 e instale a plataforma Android SDK 35. O aplicativo roda no Android 9 (API 28) ou superior.
2. No arquivo local.properties da raiz, preserve a linha sdk.dir gerada pelo Android Studio e acrescente as linhas abaixo. Substitua os valores pelas chaves de cada serviço, sem aspas.

   ```properties
   PLANTNET_API_KEY=sua_chave_plantnet
   PERENUAL_API_KEY=sua_chave_perenual
   ```

3. Sincronize o Gradle, selecione a configuração app e clique em Run com um dispositivo ou emulador. Escolha uma foto de folha ou flor e toque em **Identificar planta**. Para testar captura em emulador, configure uma câmera na definição do dispositivo virtual.
4. Na raiz do projeto, o comando abaixo gera o APK de depuração e executa os testes unitários no Windows.

   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```

As chaves são lidas do local.properties e incorporadas ao BuildConfig. O arquivo local é ignorado pelo Git e o cliente HTTP opera sem logging de URLs. As chaves podem ser extraídas do APK, o que limita essa configuração ao protótipo. Compile novamente após mudar uma chave.

## Como funciona

- A interface Compose registra os launchers da Activity Result API. O Android Photo Picker concede acesso à imagem escolhida e a câmera grava em uma URI temporária do FileProvider. A única permissão declarada é Internet.
- O ViewModel publica pelo StateFlow os estados inicial, foto selecionada, carregamento, sucesso, erro e ausência de resultados. A interface observa o estado e o ViewModel bloqueia novas consultas durante o envio.
- O repositório executa a preparação da foto em IO. O ImageUtils lê a URI via ContentResolver, usa ImageDecoder para aplicar a orientação EXIF e limita o maior lado a 2048 pixels. A imagem é convertida em um JPEG temporário, apagado ao concluir a operação.
- Retrofit envia POST para /v2/identify/all. OkHttp escreve o JPEG como a parte images, com MIME image/jpeg, e envia organs com valor auto no mesmo formulário multipart. A query leva api-key, include-related-images=true, lang=pt e nb-results=5. A foto escolhida é transmitida à Pl@ntNet somente ao solicitar a identificação.
- Gson desserializa a resposta. Os modelos filtram entradas inválidas e ordenam as sugestões pela pontuação. Coil exibe as fotos de referência com autor, fonte e licença quando informados. [Documentação da API](https://my.plantnet.org/doc/openapi) · [Créditos de imagens](https://my.plantnet.org/doc/references/using-images)

## Integração com os detalhes botânicos

Após a identificação pela Pl@ntNet, toque em **Ver detalhes da planta** ou **Ver detalhes**. O app usa o nome científico sem autoria da sugestão escolhida para buscar uma correspondência na Perenual. Com o ID da espécie, consulta e exibe rega, luz, solo, manutenção e nível de cuidado, conforme a disponibilidade. A consulta envia somente a chave e o nome científico ou ID da espécie. [Documentação da Perenual](https://perenual.com/docs/api)

Os testes unitários verificam a desserialização, os campos opcionais, a ordenação e o limite de sugestões. Um interceptor OkHttp confere o método, a query e as partes do formulário gerado pelo Retrofit sem acessar a API. A validação da câmera, do seletor de fotos e de uma consulta real requer dispositivo ou emulador. A consulta também requer conexão e uma chave válida.

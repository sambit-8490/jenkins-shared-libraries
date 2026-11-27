def call(Map stageParams) {
    def context = stageParams.context ?: '.'

    echo "=== DOCKER BUILD: ${stageParams.imageName} (context: ${context}) ==="
    sh "docker build -t ${stageParams.imageName} ${context}"
}

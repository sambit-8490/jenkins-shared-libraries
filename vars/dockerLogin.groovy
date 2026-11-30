def call(String credentialsId, String hubUser) {
    withCredentials([string(credentialsId: credentialsId, variable: 'DOCKER_PASS')]) {
        sh 'echo "$DOCKER_PASS" | docker login -u ' + hubUser + ' --password-stdin'
    }
}

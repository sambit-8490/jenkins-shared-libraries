def call(String project, String hubUser, String imageTag) {
    sh "docker push ${hubUser}/${project}:${imageTag}"
}

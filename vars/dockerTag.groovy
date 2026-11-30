def call(String project, String hubUser, String imageTag) {
    sh "docker tag ${hubUser}/${project} ${hubUser}/${project}:${imageTag}"
}

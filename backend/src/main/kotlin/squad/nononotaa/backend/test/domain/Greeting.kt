package squad.nononotaa.backend.test.domain

data class Greeting(
    val message: String,
) {
    companion object {
        fun anonymous() = Greeting("Hello")

        fun forName(name: String) = Greeting("Hello, $name")
    }
}

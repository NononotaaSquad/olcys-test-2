package squad.nononotaa.backend.test.adapter.web

import squad.nononotaa.backend.test.domain.Greeting

data class TestResponse(
    val message: String,
)

fun Greeting.toResponse() = TestResponse(message)

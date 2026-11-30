package squad.nononotaa.backend.test.adapter.web

import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import squad.nononotaa.backend.shared.util.logger
import squad.nononotaa.backend.shared.web.ApiController
import squad.nononotaa.backend.test.application.port.inbound.GreetUseCase
import squad.nononotaa.backend.test.application.port.inbound.HelloUseCase

@ApiController("/test")
class TestController(
    private val helloUseCase: HelloUseCase,
    private val greetUseCase: GreetUseCase,
) {
    @GetMapping
    fun hello(): TestResponse {
        logger.debug("GET /test")
        return helloUseCase.hello().toResponse()
    }

    @PostMapping
    fun greet(
        @Valid @RequestBody request: TestRequest,
    ): TestResponse {
        logger.debug("POST /test name={}", request.name)
        return greetUseCase.greet(request.name).toResponse()
    }

    companion object {
        private val logger = logger()
    }
}

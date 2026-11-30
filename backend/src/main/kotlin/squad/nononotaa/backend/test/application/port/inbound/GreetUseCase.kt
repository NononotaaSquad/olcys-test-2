package squad.nononotaa.backend.test.application.port.inbound

import squad.nononotaa.backend.test.domain.Greeting

interface GreetUseCase {
    fun greet(name: String): Greeting
}

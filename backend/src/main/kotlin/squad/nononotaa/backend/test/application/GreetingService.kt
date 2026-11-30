package squad.nononotaa.backend.test.application

import org.springframework.stereotype.Service
import squad.nononotaa.backend.test.application.port.inbound.GreetUseCase
import squad.nononotaa.backend.test.application.port.inbound.HelloUseCase
import squad.nononotaa.backend.test.domain.Greeting

@Service
class GreetingService :
    HelloUseCase,
    GreetUseCase {
    override fun hello() = Greeting.anonymous()

    override fun greet(name: String) = Greeting.forName(name)
}

package squad.nononotaa.backend.test.application

import spock.lang.Specification
import squad.nononotaa.backend.test.domain.Greeting

class GreetingServiceSpec extends Specification {

    def service = new GreetingService()

    def "hello greets without a name"() {
        expect:
        service.hello() == new Greeting('Hello')
    }

    def "greet greets '#name' by name"() {
        expect:
        service.greet(name) == new Greeting(expected)

        where:
        name    | expected
        'Ada'   | 'Hello, Ada'
        'Zoë Ł' | 'Hello, Zoë Ł'
    }
}

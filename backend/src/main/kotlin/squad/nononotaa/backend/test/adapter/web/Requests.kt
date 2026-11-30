package squad.nononotaa.backend.test.adapter.web

import jakarta.validation.constraints.NotBlank

data class TestRequest(
    @field:NotBlank val name: String,
)

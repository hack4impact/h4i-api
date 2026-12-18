package org.hack4impact.api.integrations

import org.springframework.modulith.events.FailedEventPublications
import org.springframework.modulith.events.ResubmissionOptions
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.TimeUnit

@Component
class FailedEventRetry(private val failed: FailedEventPublications) {
	@Scheduled(initialDelay = 10, fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
	fun retry() {
		failed.resubmit(ResubmissionOptions.defaults().withMinAge(Duration.ofMinutes(10)))
	}
}

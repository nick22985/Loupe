package com.nick22985.forensics.api.query;

import com.nick22985.forensics.api.source.PageInfo;
import com.nick22985.forensics.api.source.QueryEnd;
import com.nick22985.forensics.api.source.QueryHeader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryDriverTest {
	private final AtomicLong clock = new AtomicLong(1_000_000);
	private final List<String> sent = new ArrayList<>();
	private final List<QueryStatus> done = new ArrayList<>();
	private DriverConfig config = new DriverConfig(true, 3, 1000, 5000, 1000);
	private final QueryDriver driver = new QueryDriver(this.clock::get, this.sent::add, () -> this.config, () -> true);

	@Test
	void rateLimitsAndKeepsQueueOrder() {
		this.driver.submit(Query.fire("/a").onDone(this.done::add));
		this.driver.submit(Query.fire("/b"));
		this.driver.tick();
		this.driver.tick();
		assertEquals(List.of("/a"), this.sent);
		assertEquals(List.of(QueryStatus.FINISHED), this.done);
		this.advance(999);
		assertEquals(List.of("/a"), this.sent);
		this.advance(1);
		assertEquals(List.of("/a", "/b"), this.sent);
		assertEquals(0, this.driver.pending());
	}

	@Test
	void skipsALookupThatIsAlreadyRunningOrWaiting() {
		assertTrue(this.driver.submit(Query.of("/co l r:30").onDone(this.done::add)));
		this.driver.tick();
		assertFalse(this.driver.submit(Query.of("/co l r:30")));
		assertTrue(this.driver.submit(Query.of("/co l r:30 a:container")));
		assertFalse(this.driver.submit(Query.of("/co l r:30 a:container")));
		assertTrue(this.driver.submit(Query.fire("/co l r:30")));
		assertEquals(3, this.driver.pending());
		this.driver.accept(List.of(new QueryEnd("e")));
		assertTrue(this.driver.submit(Query.of("/co l r:30")));
	}

	@Test
	void pagesUntilTheLimit() {
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page).onDone(this.done::add));
		this.driver.tick();
		this.driver.accept(List.of(new QueryHeader("h"), new PageInfo(1, 7, "p")));
		assertFalse(this.driver.limited());
		this.advance(500);
		assertEquals(List.of("/lb x"), this.sent);
		this.advance(500);
		assertEquals(List.of("/lb x", "/lb page 2"), this.sent);
		this.driver.accept(List.of(new PageInfo(2, 7, "p")));
		this.advance(1000);
		this.driver.accept(List.of(new PageInfo(3, 7, "p")));
		this.advance(500);
		assertEquals(List.of("/lb x", "/lb page 2", "/lb page 3"), this.sent);
		assertTrue(this.driver.busy());
		this.advance(500);
		assertFalse(this.driver.busy());
		assertTrue(this.driver.limited());
		assertEquals(List.of(QueryStatus.FINISHED), this.done);
		this.driver.submit(Query.of("/lb y"));
		this.driver.tick();
		assertFalse(this.driver.limited());
	}

	@Test
	void continuesPastTheLimit() {
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page).onDone(this.done::add));
		assertFalse(this.driver.resume());
		this.driver.tick();
		this.driver.accept(List.of(new PageInfo(1, 7, "p")));
		this.advance(1000);
		this.driver.accept(List.of(new PageInfo(2, 7, "p")));
		this.advance(1000);
		this.driver.accept(List.of(new PageInfo(3, 7, "p")));
		assertFalse(this.driver.resume());
		this.advance(1000);
		assertTrue(this.driver.limited());
		assertTrue(this.driver.resume());
		assertFalse(this.driver.limited());
		assertFalse(this.driver.resume());
		this.advance(0);
		assertEquals(List.of("/lb x", "/lb page 2", "/lb page 3", "/lb page 4"), this.sent);
		this.driver.accept(List.of(new PageInfo(4, 7, "p")));
		this.advance(1000);
		assertEquals("/lb page 5", this.sent.get(this.sent.size() - 1));
		this.driver.accept(List.of(new PageInfo(5, 7, "p")));
		this.advance(1000);
		this.driver.accept(List.of(new PageInfo(6, 7, "p")));
		this.advance(1000);
		assertTrue(this.driver.limited());
		this.driver.cancel();
		assertFalse(this.driver.resume());
		assertEquals(List.of(QueryStatus.FINISHED, QueryStatus.FINISHED), this.done);
	}

	@Test
	void timesOutWithoutResults() {
		this.driver.submit(Query.of("/lb x").onDone(this.done::add));
		this.driver.tick();
		this.advance(4999);
		assertTrue(this.driver.busy());
		this.advance(1);
		assertEquals(List.of(QueryStatus.TIMED_OUT), this.done);
	}

	@Test
	void endsOnQueryEndAndCancel() {
		this.driver.submit(Query.of("/a").onDone(this.done::add));
		this.driver.submit(Query.of("/b").onDone(this.done::add));
		this.driver.tick();
		this.driver.accept(List.of(new QueryHeader("h"), new QueryEnd("e")));
		assertEquals(List.of(QueryStatus.FINISHED), this.done);
		this.advance(1000);
		assertEquals(List.of("/a", "/b"), this.sent);
		this.driver.cancel();
		assertEquals(List.of(QueryStatus.FINISHED, QueryStatus.CANCELLED), this.done);
	}

	@Test
	void anEmptyResultStillFinishes() {
		this.driver.submit(Query.of("/a").onDone(this.done::add));
		this.driver.tick();
		this.driver.accept(List.of(new QueryEnd("No results found.")));
		assertEquals(List.of(QueryStatus.FINISHED), this.done);
	}

	@Test
	void doesNotPageWhenAutoPageIsOff() {
		this.config = new DriverConfig(false, 3, 1000, 5000, 1000);
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page));
		this.driver.tick();
		this.driver.accept(List.of(new PageInfo(1, 7, "p")));
		this.advance(2000);
		assertEquals(List.of("/lb x"), this.sent);
	}

	@Test
	void cancelStaysStoppedForLatePages() {
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page).onDone(this.done::add));
		this.driver.tick();
		this.driver.accept(List.of(new PageInfo(1, 7, "p")));
		this.advance(1000);
		assertEquals("/lb page 2", this.sent.get(this.sent.size() - 1));
		this.driver.cancel();
		assertTrue(this.driver.stopped());
		this.driver.accept(List.of(new PageInfo(2, 7, "p")));
		this.advance(2000);
		assertEquals(List.of("/lb x", "/lb page 2"), this.sent);
		assertEquals(List.of(QueryStatus.CANCELLED), this.done);
		this.advance(3000);
		assertFalse(this.driver.stopped());
		this.driver.cancel();
		this.driver.submit(Query.of("/lb y"));
		this.driver.tick();
		assertFalse(this.driver.stopped());
	}

	@Test
	void resetDropsTheQueryWithoutStopping() {
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page).onDone(this.done::add));
		this.driver.tick();
		this.driver.reset();
		assertFalse(this.driver.busy());
		assertFalse(this.driver.stopped());
		assertEquals(List.of(QueryStatus.CANCELLED), this.done);
		this.advance(1000);
		this.driver.submit(Query.of("/lb y").paged(page -> "/lb page " + page));
		this.driver.tick();
		this.driver.accept(List.of(new PageInfo(1, 7, "p")));
		this.advance(1000);
		assertEquals(List.of("/lb x", "/lb y", "/lb page 2"), this.sent);
	}

	@Test
	void turningAutoPageOffHoldsThePageForContinue() {
		this.driver.submit(Query.of("/lb x").paged(page -> "/lb page " + page));
		this.driver.tick();
		this.driver.accept(List.of(new PageInfo(1, 7, "p")));
		this.config = new DriverConfig(false, 3, 1000, 5000, 1000);
		this.advance(1000);
		assertEquals(List.of("/lb x"), this.sent);
		assertTrue(this.driver.limited());
		this.advance(1000);
		assertFalse(this.driver.busy());
		assertTrue(this.driver.resume());
		this.driver.tick();
		assertEquals(List.of("/lb x", "/lb page 2"), this.sent);
	}

	private void advance(long ms) {
		this.clock.addAndGet(ms);
		this.driver.tick();
	}
}

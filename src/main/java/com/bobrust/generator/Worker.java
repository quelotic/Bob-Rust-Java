package com.bobrust.generator;

import java.util.concurrent.atomic.AtomicInteger;

class Worker {
	private final BorstImage target;
	private BorstImage current;
	public final int alpha;

	public final int w;
	public final int h;
	public float score;
	public final AtomicInteger counter = new AtomicInteger(0);

	public Worker(BorstImage target, int alpha) {
		this.w = target.width;
		this.h = target.height;
		this.target = target;
		this.alpha = alpha;
	}

	public void init(BorstImage current, float score) {
		this.current = current;
		this.score = score;
		this.counter.set(0);
	}

	public float getEnergy(Circle circle) {
		this.counter.incrementAndGet();
		int cache_index = BorstUtils.getClosestSizeIndex(circle.r);
		return BorstCore.differencePartialThread(target, current, score, alpha, cache_index, circle.x, circle.y);
	}
}

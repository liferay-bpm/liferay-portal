/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.io;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.net.SocketTimeoutException;

/**
 * Reads at most a fixed number of bytes from the wrapped stream within a fixed
 * amount of time. The stream reports the end of input once the limit is
 * reached, and fails once the timeout has elapsed.
 *
 * @author Marco Leo
 */
public class LimitedInputStream extends FilterInputStream {

	/**
	 * @param inputStream the stream to read from
	 * @param limit       the maximum number of bytes to read, or a
	 *                    nonpositive value for no limit
	 * @param timeout     the maximum number of milliseconds to keep reading,
	 *                    or a nonpositive value for no timeout
	 */
	public LimitedInputStream(
		InputStream inputStream, long limit, long timeout) {

		super(inputStream);

		_limit = limit;

		if (timeout > 0) {
			_deadline = System.currentTimeMillis() + timeout;
		}
		else {
			_deadline = Long.MAX_VALUE;
		}
	}

	@Override
	public int available() throws IOException {
		int available = super.available();

		if (_limit <= 0) {
			return available;
		}

		return (int)Math.min(available, _limit - _count);
	}

	@Override
	public boolean markSupported() {
		return false;
	}

	@Override
	public int read() throws IOException {
		if (_isLimitReached()) {
			return -1;
		}

		int b = super.read();

		if (b != -1) {
			_count++;
		}

		_checkDeadline();

		return b;
	}

	@Override
	public int read(byte[] bytes, int offset, int length) throws IOException {
		if (_isLimitReached()) {
			return -1;
		}

		if (_limit > 0) {
			length = (int)Math.min(length, _limit - _count);
		}

		int count = super.read(bytes, offset, length);

		if (count > 0) {
			_count += count;
		}

		_checkDeadline();

		return count;
	}

	@Override
	public long skip(long n) throws IOException {
		if (_isLimitReached()) {
			return 0;
		}

		if (_limit > 0) {
			n = Math.min(n, _limit - _count);
		}

		long count = super.skip(n);

		if (count > 0) {
			_count += count;
		}

		_checkDeadline();

		return count;
	}

	private void _checkDeadline() throws IOException {
		if (System.currentTimeMillis() > _deadline) {
			throw new SocketTimeoutException("Read timed out");
		}
	}

	private boolean _isLimitReached() {
		if ((_limit > 0) && (_count >= _limit)) {
			return true;
		}

		return false;
	}

	private long _count;
	private final long _deadline;
	private final long _limit;

}

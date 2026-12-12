/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.io;

import com.liferay.petra.io.StreamUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.net.SocketTimeoutException;

import java.util.Arrays;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Marco Leo
 */
public class LimitedInputStreamTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testReadBeyondLimit() throws Exception {
		byte[] bytes = _randomBytes(_LIMIT + 1);

		Assert.assertArrayEquals(
			Arrays.copyOf(bytes, _LIMIT), _toByteArray(bytes, _LIMIT, 0));
	}

	@Test
	public void testReadBeyondTimeout() throws Exception {
		InputStream inputStream = new ByteArrayInputStream(
			_randomBytes(_LIMIT)) {

			@Override
			public synchronized int read(byte[] bytes, int offset, int length) {
				try {
					Thread.sleep(100);
				}
				catch (InterruptedException interruptedException) {
					throw new RuntimeException(interruptedException);
				}

				return super.read(bytes, offset, 1);
			}

		};

		try {
			StreamUtil.toByteArray(new LimitedInputStream(inputStream, 0, 50));

			Assert.fail();
		}
		catch (SocketTimeoutException socketTimeoutException) {
			Assert.assertEquals(
				"Read timed out", socketTimeoutException.getMessage());
		}
	}

	@Test
	public void testReadSingleBytesBeyondLimit() throws Exception {
		byte[] bytes = _randomBytes(_LIMIT + 1);

		try (InputStream inputStream = new LimitedInputStream(
				new ByteArrayInputStream(bytes), _LIMIT, 0)) {

			for (int i = 0; i < _LIMIT; i++) {
				Assert.assertEquals(bytes[i], (byte)inputStream.read());
			}

			Assert.assertEquals(-1, inputStream.read());
		}
	}

	@Test
	public void testReadWithinLimit() throws Exception {
		byte[] bytes = _randomBytes(_LIMIT);

		Assert.assertArrayEquals(bytes, _toByteArray(bytes, _LIMIT, 0));
	}

	@Test
	public void testReadWithoutLimit() throws Exception {
		byte[] bytes = _randomBytes(_LIMIT + 1);

		Assert.assertArrayEquals(bytes, _toByteArray(bytes, 0, 0));
	}

	@Test
	public void testSkipBeyondLimit() throws Exception {
		try (InputStream inputStream = new LimitedInputStream(
				new ByteArrayInputStream(_randomBytes(_LIMIT + 1)), _LIMIT,
				0)) {

			Assert.assertEquals(_LIMIT, inputStream.skip(_LIMIT + 1));
			Assert.assertEquals(-1, inputStream.read());
		}
	}

	private byte[] _randomBytes(int length) {
		byte[] bytes = new byte[length];

		for (int i = 0; i < length; i++) {
			bytes[i] = (byte)RandomTestUtil.randomInt(0, 255);
		}

		return bytes;
	}

	private byte[] _toByteArray(byte[] bytes, long limit, long timeout)
		throws IOException {

		return StreamUtil.toByteArray(
			new LimitedInputStream(
				new ByteArrayInputStream(bytes), limit, timeout));
	}

	private static final int _LIMIT = 10;

}

/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {setPrioritiesByOrder, sortByPriority} from '../../utils/priority';

const getItem = (id: number, priority?: number) => ({id, priority});

describe('setPrioritiesByOrder', () => {
	it('sets priorities that follow the order of the items', () => {
		expect(
			setPrioritiesByOrder([getItem(3, 1000), getItem(1), getItem(2, 5)])
		).toEqual([getItem(3, 1000), getItem(1, 2000), getItem(2, 3000)]);
	});
});

describe('sortByPriority', () => {
	it('orders the items by priority', () => {
		expect(
			sortByPriority([
				getItem(1, 3000),
				getItem(2, 1000),
				getItem(3, 2000),
			]).map(({id}) => id)
		).toEqual([2, 3, 1]);
	});

	it('orders the items with the same priority by ID', () => {
		expect(
			sortByPriority([
				getItem(3, 1000),
				getItem(1, 1000),
				getItem(2),
			]).map(({id}) => id)
		).toEqual([2, 1, 3]);
	});
});

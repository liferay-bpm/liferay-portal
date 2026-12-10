/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook, waitFor} from '@testing-library/react';

import useTaskTree from '../../js/components/props_transformer/views/tree_table_view/hooks/useTaskTree';
import {ITask} from '../../js/utils/types';

const mockGetSubtasks = jest.fn();

jest.mock('../../js/utils/api', () => ({
	getSubtasks: (...args: any[]) => mockGetSubtasks(...args),
}));

const API_URL = '/o/search/v1.0/search?filter=(objectDefinitionId eq 1)';

function createTask(id: number, title = `Task ${id}`, parentTaskId?: number) {
	return {
		actions: {},
		embedded: {
			cmpTaskToCMPTasks: [],
			id,
			r_cmpTaskToCMPTasks_c_cmpTaskId: parentTaskId,
			title,
		},
	} as unknown as ITask;
}

function getTaskIds(tasks?: ITask[]) {
	return tasks?.map((task) => task.embedded.id);
}

function mockSubtasks(...subtasks: ITask[]) {
	mockGetSubtasks.mockResolvedValueOnce({
		data: {items: subtasks},
		error: null,
	});
}

function renderTaskTree({
	flat = false,
	items,
	requestPage = jest.fn(),
	total = items.length,
	updateDataSetItems = jest.fn(),
}: {
	flat?: boolean;
	items: ITask[];
	requestPage?: jest.Mock;
	total?: number;
	updateDataSetItems?: jest.Mock;
}) {
	const view = renderHook(
		({items}: {items: ITask[]}) =>
			useTaskTree({
				apiURL: API_URL,
				flat,
				items,
				requestPage,
				total,
				updateDataSetItems,
			}),
		{initialProps: {items}}
	);

	// Rerenders with the items the hook wrote last, as the data set would.

	const applyDataSetItems = () =>
		view.rerender({items: updateDataSetItems.mock.calls.at(-1)[0].items});

	return {...view, applyDataSetItems, updateDataSetItems};
}

describe('useTaskTree', () => {
	beforeEach(() => {
		mockGetSubtasks.mockReset();
	});

	it('appends the next page to the data set items and returns its new tasks', async () => {
		const task1 = createTask(1);
		const task2 = createTask(2);

		const requestPage = jest.fn().mockResolvedValue({
			items: [task2, createTask(3)],
			lastPage: 2,
			page: 2,
			stale: false,
			totalCount: 3,
		});

		const {result, updateDataSetItems} = renderTaskTree({
			items: [task1, task2],
			requestPage,
			total: 3,
		});

		expect(result.current.hasMore).toBe(true);

		let nextTasks: ITask[] = [];

		await act(async () => {
			nextTasks = await result.current.loadMore();
		});

		expect(nextTasks).toEqual([
			expect.objectContaining({
				embedded: expect.objectContaining({id: 3}),
			}),
		]);
		expect(requestPage).toHaveBeenCalledWith(2);
		expect(updateDataSetItems).toHaveBeenCalledWith({
			items: [
				task1,
				task2,
				expect.objectContaining({
					embedded: expect.objectContaining({id: 3}),
				}),
			],
			lastPage: 2,
			page: 2,
			totalCount: 3,
		});
	});

	it('counts the top-level tasks only against the total', () => {
		const {result} = renderTaskTree({
			items: [createTask(1), createTask(2, 'Subtask 2', 1)],
			total: 2,
		});

		expect(result.current.hasMore).toBe(true);
	});

	it('does not append a stale page', async () => {
		const requestPage = jest.fn().mockResolvedValue({
			items: [createTask(2)],
			lastPage: 2,
			page: 2,
			stale: true,
			totalCount: 2,
		});

		const {result, updateDataSetItems} = renderTaskTree({
			items: [createTask(1)],
			requestPage,
			total: 2,
		});

		await act(() => result.current.loadMore());

		expect(updateDataSetItems).not.toHaveBeenCalled();
	});

	it('does not reload the subtasks when the view appends a page', async () => {
		const task1 = createTask(1);

		mockSubtasks(createTask(10, 'Subtask 10', 1));

		const requestPage = jest.fn().mockResolvedValue({
			items: [createTask(2)],
			lastPage: 2,
			page: 2,
			stale: false,
			totalCount: 2,
		});

		const {applyDataSetItems, result} = renderTaskTree({
			items: [task1],
			requestPage,
			total: 2,
		});

		await act(() => result.current.loadSubtasks(task1));

		applyDataSetItems();

		await act(() => result.current.loadMore());

		applyDataSetItems();

		expect(mockGetSubtasks).toHaveBeenCalledTimes(1);
		expect(getTaskIds(result.current.treeTasks)).toEqual([1, 2]);
		expect(getTaskIds(result.current.treeTasks[0].children)).toEqual([10]);
	});

	it('lists the tasks flat with a search or a filter', () => {
		const {result} = renderTaskTree({
			flat: true,
			items: [createTask(1), createTask(2, 'Subtask 2', 1)],
		});

		expect(getTaskIds(result.current.treeTasks)).toEqual([1, 2]);
		expect(result.current.treeTasks[0].children).toBeUndefined();
	});

	it('puts the subtasks loaded on expand after their task and nests them', async () => {
		const task = createTask(1);

		mockSubtasks(
			createTask(2, 'Subtask 2', 1),
			createTask(3, 'Subtask 3', 1)
		);

		const {applyDataSetItems, result, updateDataSetItems} = renderTaskTree({
			items: [task, createTask(4)],
		});

		await act(() => result.current.loadSubtasks(task));

		expect(mockGetSubtasks).toHaveBeenCalledWith({
			apiURL: API_URL,
			parentTaskId: 1,
			sorts: undefined,
		});
		expect(getTaskIds(updateDataSetItems.mock.calls[0][0].items)).toEqual([
			1, 2, 3, 4,
		]);

		applyDataSetItems();

		expect(getTaskIds(result.current.treeTasks)).toEqual([1, 4]);
		expect(getTaskIds(result.current.treeTasks[0].children)).toEqual([
			2, 3,
		]);
	});

	it('reloads the subtasks of the expanded tasks when the data set items change', async () => {
		const task = createTask(1);

		mockSubtasks(
			createTask(2, 'Subtask 2', 1),
			createTask(3, 'Subtask 3', 1)
		);

		const {applyDataSetItems, rerender, result, updateDataSetItems} =
			renderTaskTree({items: [task]});

		await act(() => result.current.loadSubtasks(task));

		applyDataSetItems();

		act(() => result.current.onExpandedChange(new Set([1])));

		mockSubtasks(createTask(3, 'Subtask 3', 1));

		rerender({items: [createTask(1)]});

		await waitFor(() =>
			expect(
				getTaskIds(updateDataSetItems.mock.calls.at(-1)[0].items)
			).toEqual([1, 3])
		);

		applyDataSetItems();

		expect(mockGetSubtasks).toHaveBeenCalledTimes(2);
		expect(getTaskIds(result.current.treeTasks[0].children)).toEqual([3]);
	});

	it('removes the subtasks of a collapsed task from the data set items', async () => {
		const task = createTask(1);

		mockSubtasks(
			createTask(2, 'Subtask 2', 1),
			createTask(3, 'Subtask 3', 1)
		);

		const {applyDataSetItems, result, updateDataSetItems} = renderTaskTree({
			items: [task, createTask(4)],
		});

		await act(() => result.current.loadSubtasks(task));

		applyDataSetItems();

		act(() => result.current.onExpandedChange(new Set([1])));
		act(() => result.current.onExpandedChange(new Set()));

		expect(
			getTaskIds(updateDataSetItems.mock.calls.at(-1)[0].items)
		).toEqual([1, 4]);
	});

	it('throws when the subtasks cannot be loaded', async () => {
		mockGetSubtasks.mockResolvedValueOnce({data: null, error: 'Error'});

		const task = createTask(1);

		const {result} = renderTaskTree({items: [task]});

		await expect(result.current.loadSubtasks(task)).rejects.toThrow(
			'Error'
		);
	});

	it('updates a task in the data set items after a row action', () => {
		const {result, updateDataSetItems} = renderTaskTree({
			items: [createTask(1, 'Old title'), createTask(2)],
		});

		act(() => {
			result.current.updateTask({
				actions: {},
				embedded: {id: 1, title: 'Updated title'},
			} as any);
		});

		const [updatedTask, otherTask] =
			updateDataSetItems.mock.calls[0][0].items;

		expect(updatedTask.embedded.title).toBe('Updated title');
		expect(otherTask.embedded.id).toBe(2);
	});
});

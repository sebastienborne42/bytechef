import {act, renderHook} from '@testing-library/react';
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';

import {usePushToTalk} from '../usePushToTalk';

class FakeMediaRecorder {
    static isTypeSupported = vi.fn(() => true);

    ondataavailable: ((event: {data: Blob}) => void) | null = null;
    onstop: (() => void) | null = null;
    state = 'inactive';

    constructor(
        public stream: unknown,
        public options: {mimeType: string}
    ) {}

    start(): void {
        this.state = 'recording';
    }

    stop(): void {
        this.state = 'inactive';
        this.ondataavailable?.({data: new Blob(['audio'], {type: 'audio/webm'})});
        this.onstop?.();
    }
}

describe('usePushToTalk', () => {
    beforeEach(() => {
        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        (globalThis as any).MediaRecorder = FakeMediaRecorder;
        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        (globalThis.navigator as any).mediaDevices = {
            getUserMedia: vi.fn().mockResolvedValue({getTracks: () => [{stop: vi.fn()}]}),
        };
        globalThis.fetch = vi.fn().mockResolvedValue({
            json: async () => ({text: 'hello world'}),
            ok: true,
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
        }) as any;
    });

    afterEach(() => {
        vi.restoreAllMocks();
    });

    it('records, uploads the clip, and reports the transcript', async () => {
        const onTranscript = vi.fn();
        const {result} = renderHook(() => usePushToTalk({onTranscript, workspaceId: 3}));

        await act(async () => {
            await result.current.start();
        });

        expect(result.current.isRecording).toBe(true);

        await act(async () => {
            result.current.stop();

            await new Promise((resolve) => setTimeout(resolve, 10));
        });

        expect(globalThis.fetch).toHaveBeenCalledWith(
            '/api/platform/internal/ai/transcribe',
            expect.objectContaining({method: 'POST'})
        );

        const [, init] = vi.mocked(globalThis.fetch).mock.calls[0];

        expect((init?.body as FormData).get('workspaceId')).toBe('3');
        expect(onTranscript).toHaveBeenCalledWith('hello world');
    });

    it('reports an error when the request fails', async () => {
        globalThis.fetch = vi.fn().mockResolvedValue({
            ok: false,
            status: 500,
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
        }) as any;

        const onError = vi.fn();
        const onTranscript = vi.fn();
        const {result} = renderHook(() => usePushToTalk({onError, onTranscript, workspaceId: 3}));

        await act(async () => {
            await result.current.start();
        });

        await act(async () => {
            result.current.stop();

            await new Promise((resolve) => setTimeout(resolve, 10));
        });

        expect(onError).toHaveBeenCalled();
        expect(onTranscript).not.toHaveBeenCalled();
    });

    it('reports the server problem detail when the speech-to-text key is missing', async () => {
        const detail = 'Speech-to-text is unavailable: the OpenAI API key is not configured.';

        globalThis.fetch = vi.fn().mockResolvedValue({
            clone: () => ({json: async () => ({detail, title: 'Error'})}),
            ok: false,
            status: 400,
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
        }) as any;

        const onError = vi.fn();
        const {result} = renderHook(() => usePushToTalk({onError, onTranscript: vi.fn(), workspaceId: 3}));

        await act(async () => {
            await result.current.start();
        });

        await act(async () => {
            result.current.stop();

            await new Promise((resolve) => setTimeout(resolve, 10));
        });

        expect(onError).toHaveBeenCalledWith(expect.objectContaining({message: detail}));
    });

    it('reports a denied microphone without recording', async () => {
        const deniedError = new DOMException('Permission denied', 'NotAllowedError');

        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        (globalThis.navigator as any).mediaDevices = {getUserMedia: vi.fn().mockRejectedValue(deniedError)};

        const onError = vi.fn();
        const {result} = renderHook(() => usePushToTalk({onError, onTranscript: vi.fn(), workspaceId: 3}));

        await act(async () => {
            await result.current.start();
        });

        expect(onError).toHaveBeenCalledWith(deniedError);
        expect(result.current.isRecording).toBe(false);
        expect(globalThis.fetch).not.toHaveBeenCalled();
    });

    it('stops the recorder and the microphone tracks on unmount without uploading', async () => {
        const stopTrack = vi.fn();
        const recorders: FakeMediaRecorder[] = [];

        class TrackedMediaRecorder extends FakeMediaRecorder {
            constructor(stream: unknown, options: {mimeType: string}) {
                super(stream, options);

                recorders.push(this);
            }
        }

        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        (globalThis as any).MediaRecorder = TrackedMediaRecorder;
        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        (globalThis.navigator as any).mediaDevices = {
            getUserMedia: vi.fn().mockResolvedValue({getTracks: () => [{stop: stopTrack}]}),
        };

        const onTranscript = vi.fn();
        const {result, unmount} = renderHook(() => usePushToTalk({onTranscript, workspaceId: 3}));

        await act(async () => {
            await result.current.start();
        });

        expect(recorders[0]?.state).toBe('recording');

        unmount();

        await new Promise((resolve) => setTimeout(resolve, 10));

        expect(recorders[0]?.state).toBe('inactive');
        expect(stopTrack).toHaveBeenCalled();
        expect(globalThis.fetch).not.toHaveBeenCalled();
        expect(onTranscript).not.toHaveBeenCalled();
    });
});

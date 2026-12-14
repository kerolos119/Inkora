import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mapReview, mapComment, mapPost, mapShipping, realApi } from '../services/realapi';

describe('mappers', () => {
  it('mapReview falls back to userName and defaults safely', () => {
    const r = mapReview({ id: 1, bookId: 2, userId: 3, userName: 'Sara', rating: '5', status: 'APPROVED' });
    expect(r).toMatchObject({ id: '1', bookId: '2', userName: 'Sara', rating: 5, comment: '', status: 'APPROVED' });
  });

  it('mapComment accepts both postId and newsId', () => {
    expect(mapComment({ id: 'a', newsId: 'n1', userId: 'u' }).postId).toBe('n1');
    expect(mapComment({ id: 'a', postId: 'p1', userId: 'u' }).postId).toBe('p1');
  });

  it('mapPost reads likeCount and never returns undefined tags', () => {
    const p = mapPost({ id: 'p', title: 'T', likeCount: 4 });
    expect(p.likesCount).toBe(4);
    expect(p.tags).toEqual([]);
    expect(p.isLiked).toBe(false);
  });

  it('mapShipping keeps a missing free-shipping threshold as null', () => {
    expect(mapShipping({ fee: '5.00' })).toEqual({ fee: 5, freeShippingThreshold: null });
    expect(mapShipping({ fee: 5, freeShippingThreshold: '50' }).freeShippingThreshold).toBe(50);
  });
});

describe('realApi.getBooks', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn(async (url: string) => {
      const body = url.endsWith('/book/all')
        ? [{ id: 'b1', bookTitle: 'Dune', authorId: 'a1', authorName: 'Frank', categoryId: ['c2', 'c9'], price: 12.5, stock: 3, isActive: true, rating: 4.5, reviewCount: 2 }]
        : url.endsWith('/category/all') ? [{ id: 'c2', name: 'Science Fiction' }] : [];
      return new Response(JSON.stringify(body), { status: 200, headers: { 'Content-Type': 'application/json' } });
    }));
  });

  it('adds category names and ignores unknown category ids', async () => {
    const [book] = await realApi.getBooks();
    expect(book.categoryNames).toEqual(['Science Fiction']);
    expect(book.price).toBe(12.5);
    expect(book.rating).toBe(4.5);
    expect(book.reviewCount).toBe(2);
  });
});

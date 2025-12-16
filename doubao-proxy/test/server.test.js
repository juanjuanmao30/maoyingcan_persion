const request = require('supertest');
const nock = require('nock');
let app;

beforeAll(() => {
  // Require server as a module to allow jest to run in same process
  app = require('../server');
});

afterAll(() => {
  // close server if needed
  if (app && app.close) app.close();
});

describe('Doubao proxy basic behavior', () => {
  test('POST without areas should return 400', async () => {
    const res = await request(app).post('/v1/generate_study_plan').send({});
    expect(res.statusCode).toBe(400);
    expect(res.body).toHaveProperty('error');
  });

  test('returns simulated plans when DOUBAO not configured', async () => {
    // Ensure env variables are unset for this test
    delete process.env.DOUBAO_API_BASE;
    delete process.env.DOUBAO_API_KEY;

    const res = await request(app).post('/v1/generate_study_plan').send({ areas: ['听力','阅读'], dailyMinutes: 60 });
    expect(res.statusCode).toBe(200);
    expect(Array.isArray(res.body)).toBe(true);
    expect(res.body.length).toBe(2);
    expect(res.body[0]).toHaveProperty('title');
  });

  test('forwards request to Doubao when configured', async () => {
    // Set env for this test
    process.env.DOUBAO_API_BASE = 'https://doubao.example';
    process.env.DOUBAO_API_KEY = 'testkey';

    // Mock Doubao backend
    const scope = nock('https://doubao.example')
      .post('/v1/generate_study_plan')
      .reply(200, [
        { title: '听力 强化', description: 'desc', durationMinutes: 20 }
      ]);

    const res = await request(app).post('/v1/generate_study_plan').send({ areas: ['听力'], dailyMinutes: 20 });
    expect(res.statusCode).toBe(200);
    expect(Array.isArray(res.body)).toBe(true);
    expect(res.body[0].title).toBe('听力 强化');

    scope.done();
  }, 10000);
});

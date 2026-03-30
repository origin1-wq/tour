import client from './client'

export const merchantApi = {
  list: () => client.get('/merchants'),
  uploadQualification: (file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return client.post('/merchants/qualifications', fd)
  }
}
